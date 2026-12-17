package bureau.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import bureau.android.R;
import bureau.android.databinding.ItemOrderBinding;
import bureau.android.model.TranslationOrder;
import bureau.android.util.OrderText;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.Holder> {
    private final List<TranslationOrder> items = new ArrayList<>();
    private final Consumer<TranslationOrder> open;
    private final Map<String, String> selected;
    private final Runnable changed;

    public OrderAdapter(Consumer<TranslationOrder> open, Map<String, String> selected, Runnable changed) {
        this.open = open;
        this.selected = selected;
        this.changed = changed;
    }

    public void clearSelection() {
        if (selected == null) return;
        selected.clear();
        notifyItemRangeChanged(0, items.size());
        changed.run();
    }

    public void submit(List<TranslationOrder> data) {
        int count = items.size();
        items.clear();
        notifyItemRangeRemoved(0, count);
        items.addAll(data);
        notifyItemRangeInserted(0, items.size());
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemOrderBinding row;

        Holder(ItemOrderBinding row) {
            super(row.getRoot());
            this.row = row;
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(ItemOrderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TranslationOrder item = items.get(position);
        ItemOrderBinding row = holder.row;
        row.number.setText(item.orderNumber);
        var context = row.getRoot().getContext();
        row.status.setText(item.archived ? context.getString(R.string.archived) : item.status.toString());
        row.urgent.setVisibility(item.urgent ? View.VISIBLE : View.GONE);
        row.title.setText(item.title);
        row.client.setText(item.clientName);
        row.languages.setText(context.getString(R.string.language_pair, item.sourceLanguage, item.targetLanguage));
        row.deadline.setText(context.getString(R.string.deadline_status, OrderText.date(item.deadline), item.deadlineState));
        row.total.setText(context.getString(R.string.order_total, item.wordCount, OrderText.price(item.price)));
        row.getRoot().setOnClickListener(v -> open.accept(item));
        if (selected != null) {
            row.select.setVisibility(View.VISIBLE);
            row.select.setContentDescription(context.getString(R.string.select_order, item.orderNumber));
            row.select.setChecked(selected.containsKey(item.id));
            row.select.setOnClickListener(v -> {
                if (!row.select.isChecked()) {
                    selected.remove(item.id);
                } else if (selected.size() < 200) {
                    selected.put(item.id, item.orderNumber);
                } else {
                    row.select.setChecked(false);
                    android.widget.Toast.makeText(context, "Можно выбрать до 200 заказов.",
                            android.widget.Toast.LENGTH_SHORT).show();
                }
                changed.run();
            });
        }
    }

    @Override
    public int getItemCount() { return items.size(); }
}
