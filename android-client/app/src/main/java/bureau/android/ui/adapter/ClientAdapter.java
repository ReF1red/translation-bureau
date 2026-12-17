package bureau.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import bureau.android.R;
import bureau.android.databinding.ItemClientBinding;
import bureau.android.model.Client;

public class ClientAdapter extends RecyclerView.Adapter<ClientAdapter.Holder> {
    private final List<Client> items = new ArrayList<>();
    private final Consumer<Client> open;

    public ClientAdapter(Consumer<Client> open) {
        this.open = open;
    }

    public void submit(List<Client> data) {
        int count = items.size();
        items.clear();
        notifyItemRangeRemoved(0, count);
        items.addAll(data);
        notifyItemRangeInserted(0, items.size());
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemClientBinding row;

        Holder(ItemClientBinding row) {
            super(row.getRoot());
            this.row = row;
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(ItemClientBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Client item = items.get(position);
        ItemClientBinding row = holder.row;
        row.name.setText(item.name);
        row.email.setText(item.email);
        row.phone.setText(item.phone);
        row.phone.setVisibility(item.phone == null || item.phone.isEmpty() ? View.GONE : View.VISIBLE);
        row.active.setText(item.active ? R.string.active : R.string.disabled);
        if (open != null) row.getRoot().setOnClickListener(v -> open.accept(item));
    }

    @Override
    public int getItemCount() { return items.size(); }
}
