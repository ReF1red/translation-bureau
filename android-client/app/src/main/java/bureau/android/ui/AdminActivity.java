package bureau.android.ui;

import android.os.Bundle;
import android.view.View;

import bureau.android.R;
import bureau.android.databinding.ActivityAdminBinding;
import bureau.android.model.Admin;
import retrofit2.Call;

abstract class AdminActivity<T> extends BureauActivity {
    protected ActivityAdminBinding binding;
    private int page;
    private int pages;

    protected abstract void setup(Bundle state);
    protected abstract int emptyMessage();
    protected abstract Call<Admin.Page<T>> pageRequest(int page, int size);
    protected abstract void addRow(T item);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing() || !admin()) {
            finish();
            return;
        }
        binding = ActivityAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.refresh.setOnRefreshListener(() -> {
            if (!loading()) load();
        });
        binding.previous.setOnClickListener(v -> { page--; load(); });
        binding.next.setOnClickListener(v -> { page++; load(); });
        if (state != null) page = state.getInt("page");
        setup(state);
        load();
    }

    protected void firstPage() {
        page = 0;
        load();
    }

    protected void load() {
        binding.message.setVisibility(View.GONE);
        binding.list.removeAllViews();
        request(pageRequest(page, 10), result -> {
            pages = result.totalPages;
            if (page > 0 && result.content.isEmpty()) {
                page = Math.max(0, pages - 1);
                load();
                return;
            }
            if (result.content.isEmpty()) {
                binding.message.setText(emptyMessage());
                binding.message.setVisibility(View.VISIBLE);
            }
            for (T item : result.content) addRow(item);
            binding.page.setText(getString(R.string.page_info, pages == 0 ? 0 : page + 1,
                    pages, result.totalElements));
            binding.scroll.scrollTo(0, 0);
            busy(false);
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("page", page);
    }

    @Override
    protected void busy(boolean loading) {
        binding.refresh.setRefreshing(loading);
        binding.create.setEnabled(!loading);
        binding.search.setEnabled(!loading);
        binding.previous.setEnabled(!loading && page > 0);
        binding.next.setEnabled(!loading && page + 1 < pages);
    }

    @Override
    protected void failed(int code, String message) {
        binding.message.setText(message);
        binding.message.setVisibility(View.VISIBLE);
        binding.page.setText(null);
        if (code == 403) finish();
    }
}
