package bureau.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import bureau.android.R;
import bureau.android.databinding.ActivityOrderDetailBinding;
import bureau.android.model.TranslationOrder;
import bureau.android.util.OrderText;

public class OrderDetailActivity extends BureauActivity {
    private ActivityOrderDetailBinding binding;
    private TranslationOrder order;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing()) return;
        binding = ActivityOrderDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.retry.setOnClickListener(v -> load());
        binding.edit.setOnClickListener(v -> startActivity(new Intent(this, OrderEditActivity.class)
                .putExtra("id", order.id)));
        binding.archive.setOnClickListener(v -> changeArchive());
        binding.delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage("Удалить заказ " + order.orderNumber + " навсегда? Восстановить его не получится.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.remove, (dialog, which) ->
                        request(api.deleteOrder(order.id, order.version), ignored -> {
                            notice("Заказ удалён.");
                            finish();
                        }))
                .show());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isFinishing() && !loading()) load();
    }

    private void load() {
        binding.retry.setVisibility(View.GONE);
        binding.content.setVisibility(View.GONE);
        request(api.order(getIntent().getStringExtra("id")), this::showOrder);
    }

    private void showOrder(TranslationOrder data) {
        order = data;
        binding.toolbar.setTitle(order.orderNumber);
        binding.title.setText(order.title);
        binding.status.setText(order.archived ? getString(R.string.archived_status, order.status) : order.status.toString());
        binding.urgent.setText(order.urgent ? R.string.urgent : R.string.normal);
        binding.clientName.setText(order.clientName);
        binding.languages.setText(getString(R.string.language_pair, order.sourceLanguage, order.targetLanguage));
        binding.description.setText(order.description == null || order.description.isEmpty() ? "—" : order.description);
        binding.total.setText(getString(R.string.order_total, order.wordCount, OrderText.price(order.price)));
        binding.deadline.setText(getString(R.string.deadline_status, OrderText.date(order.deadline), order.deadlineState));
        binding.tags.setText(order.tags.isEmpty() ? "—" : String.join(", ", order.tags));
        binding.created.setText(OrderText.time(order.createdAt));
        binding.edit.setVisibility(canEdit() && order.editable() ? View.VISIBLE : View.GONE);
        binding.archive.setVisibility(canEdit() ? View.VISIBLE : View.GONE);
        binding.archive.setText(order.archived ? R.string.restore : R.string.archive);
        binding.delete.setVisibility(admin() && order.archived ? View.VISIBLE : View.GONE);
        binding.content.setVisibility(View.VISIBLE);
    }

    private void changeArchive() {
        var call = order.archived ? api.restoreOrder(order.id, order.version)
                : api.archiveOrder(order.id, order.version);
        request(call, ignored -> {
            notice(order.archived ? "Заказ восстановлен." : "Заказ перемещён в архив.");
            load();
        });
    }

    @Override
    protected void busy(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.edit.setEnabled(!loading);
        binding.archive.setEnabled(!loading);
        binding.delete.setEnabled(!loading);
    }

    @Override
    protected void failed(int code, String message) {
        notice(message);
        binding.retry.setVisibility(View.VISIBLE);
        if (code == 409) load();
        if (code == 404) finish();
    }
}
