package bureau.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.NumberFormat;
import java.util.Locale;

import bureau.android.R;
import bureau.android.databinding.ActivityAnalyticsBinding;
import bureau.android.databinding.ItemMetricBinding;
import bureau.android.model.Analytics;

public class AnalyticsActivity extends BureauActivity {
    private ActivityAnalyticsBinding binding;
    private final NumberFormat numbers = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru"));

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing()) return;
        binding = ActivityAnalyticsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.refresh.setOnRefreshListener(this::load);
        numbers.setMaximumFractionDigits(2);
        load();
    }

    private void load() {
        binding.message.setVisibility(View.GONE);
        request(api.analytics(), this::showSummary);
    }

    private void showSummary(Analytics data) {
        section(binding.summary, R.string.order_summary);
        row(binding.summary, getString(R.string.total_orders), data.total);
        row(binding.summary, getString(R.string.active_orders), data.active);
        row(binding.summary, getString(R.string.archived), data.archived);
        row(binding.summary, getString(R.string.urgent_orders), data.urgent);
        row(binding.summary, getString(R.string.average_words), data.averageWordCount);

        section(binding.status, R.string.by_status);
        data.byStatus.forEach((key, count) -> row(binding.status, key.toString(), count));
        section(binding.deadline, R.string.by_deadline);
        data.byDeadlineState.forEach((key, count) -> row(binding.deadline, key.toString(), count));
        section(binding.clients, R.string.by_client);
        for (Analytics.ClientCount client : data.byClient) row(binding.clients, client.name, client.count);
        binding.clients.setVisibility(data.byClient.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void section(LinearLayout group, int title) {
        group.removeAllViews();
        TextView heading = new TextView(this);
        heading.setTextAppearance(R.style.ItemTitle);
        heading.setText(title);
        group.addView(heading);
    }

    private void row(LinearLayout group, String label, Number value) {
        ItemMetricBinding item = ItemMetricBinding.inflate(getLayoutInflater(), group, true);
        item.label.setText(label);
        item.value.setText(numbers.format(value));
    }

    @Override
    protected void busy(boolean loading) {
        binding.refresh.setRefreshing(loading);
    }

    @Override
    protected void failed(int code, String message) {
        binding.message.setText(message);
        binding.message.setVisibility(View.VISIBLE);
    }
}
