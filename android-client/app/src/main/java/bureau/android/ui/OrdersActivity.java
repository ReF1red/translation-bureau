package bureau.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

import androidx.appcompat.app.AlertDialog;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import bureau.android.R;
import bureau.android.databinding.ActivityOrdersBinding;
import bureau.android.databinding.DialogFiltersBinding;
import bureau.android.model.Client;
import bureau.android.model.TranslationOrder;
import bureau.android.ui.adapter.OrderAdapter;

public class OrdersActivity extends BureauActivity {
    private static final int PAGE_SIZE = 5;
    private ActivityOrdersBinding binding;
    private OrderAdapter adapter;
    private Map<String, String> filters = OrderFilters.defaults();
    private String query = "";
    private int page;
    private int totalPages;
    private final Map<String, String> selected = new LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing()) return;
        binding = ActivityOrdersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.toolbar.inflateMenu(R.menu.orders);
        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() != R.id.csv || loading()) return false;
            Bundle params = new Bundle();
            parameters().forEach(params::putString);
            startActivity(new Intent(this, CsvActivity.class).putExtra("filters", params));
            return true;
        });
        if (state != null) {
            page = state.getInt("page");
            query = state.getString("query", "");
            Bundle saved = state.getBundle("filters");
            Bundle selection = state.getBundle("selected");
            if (canEdit() && selection != null) {
                for (String id : selection.keySet()) selected.put(id, selection.getString(id));
            }
            if (saved != null) {
                filters.clear();
                for (String key : saved.keySet()) filters.put(key, saved.getString(key));
            }
        }
        adapter = new OrderAdapter(order -> startActivity(new Intent(this, OrderDetailActivity.class)
                .putExtra("id", order.id)), canEdit() ? selected : null, this::showSelection);
        binding.clearSelection.setOnClickListener(v -> adapter.clearSelection());
        binding.bulk.setOnClickListener(v -> BulkDialog.show(this, selected, input ->
                request(api.bulk(input), result -> {
                    BulkDialog.report(this, selected, result);
                    adapter.clearSelection();
                    load();
                })));
        showSelection();
        binding.list.setAdapter(adapter);
        binding.refresh.setOnRefreshListener(() -> {
            if (!loading()) load();
        });
        binding.search.setOnClickListener(v -> search());
        binding.query.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            search();
            return true;
        });
        binding.filters.setOnClickListener(v -> request(api.clients(), this::showFilters));
        binding.previous.setOnClickListener(v -> { page--; load(); });
        binding.next.setOnClickListener(v -> { page++; load(); });
        binding.create.setOnClickListener(v -> startActivity(new Intent(this, OrderEditActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        binding.create.setVisibility(canEdit() ? View.VISIBLE : View.GONE);
        if (!loading()) load();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page);
        out.putString("query", query);
        Bundle saved = new Bundle();
        filters.forEach(saved::putString);
        out.putBundle("filters", saved);
        Bundle selection = new Bundle();
        selected.forEach(selection::putString);
        out.putBundle("selected", selection);
    }

    private void showSelection() {
        binding.selection.setVisibility(selected.isEmpty() ? View.GONE : View.VISIBLE);
        binding.bulk.setText(getString(R.string.bulk_count, selected.size()));
    }

    private void search() {
        adapter.clearSelection();
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(binding.query.getWindowToken(), 0);
        query = binding.query.getText().toString().trim();
        page = 0;
        load();
    }

    private Map<String, String> parameters() {
        Map<String, String> params = new HashMap<>(filters);
        if (!query.isEmpty()) params.put("q", query);
        return params;
    }

    private void load() {
        binding.message.setVisibility(View.GONE);
        binding.filters.setText(filters.equals(OrderFilters.defaults()) ? R.string.filters : R.string.filters_on);
        request(api.orders(parameters(), page, PAGE_SIZE), this::showOrders);
    }

    private void showOrders(TranslationOrder.Page result) {
        totalPages = result.totalPages;
        if (page > 0 && result.content.isEmpty()) {
            page = Math.max(0, totalPages - 1);
            load();
            return;
        }
        adapter.submit(result.content);
        binding.list.scrollToPosition(0);
        if (result.content.isEmpty()) {
            binding.message.setText(R.string.no_orders);
            binding.message.setVisibility(View.VISIBLE);
        }
        binding.page.setText(getString(R.string.page_info, totalPages == 0 ? 0 : page + 1,
                totalPages, result.totalElements));
        busy(false);
    }

    private void showFilters(List<Client> clients) {
        DialogFiltersBinding form = DialogFiltersBinding.inflate(getLayoutInflater());
        OrderFilters editor = new OrderFilters(form, filters, clients);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.filters)
                .setView(form.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.reset, (d, which) -> {
                    binding.query.setText("");
                    filters = OrderFilters.defaults();
                    search();
                })
                .setPositiveButton(R.string.apply, null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Map<String, String> selected = editor.read();
            if (selected == null) return;
            filters = selected;
            dialog.dismiss();
            search();
        });
    }

    @Override
    protected void busy(boolean loading) {
        binding.bulk.setEnabled(!loading);
        binding.clearSelection.setEnabled(!loading);
        binding.search.setEnabled(!loading);
        binding.query.setEnabled(!loading);
        binding.create.setEnabled(!loading);
        binding.refresh.setRefreshing(loading);
        binding.previous.setEnabled(!loading && page > 0);
        binding.next.setEnabled(!loading && page + 1 < totalPages);
        binding.filters.setEnabled(!loading);
        binding.list.setVisibility(loading ? View.INVISIBLE : View.VISIBLE);
    }

    @Override
    protected void failed(int code, String message) {
        binding.message.setText(message);
        binding.message.setVisibility(View.VISIBLE);
        adapter.submit(java.util.Collections.emptyList());
        binding.page.setText("");
    }
}
