package bureau.android.ui;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

import bureau.android.R;
import bureau.android.databinding.ItemEventBinding;
import bureau.android.model.Admin;
import bureau.android.util.OrderText;
import retrofit2.Call;

public class AuditActivity extends AdminActivity<Admin.Event> {
    private String query = "";

    @Override
    protected void setup(Bundle state) {
        if (state != null) query = state.getString("query", "");
        binding.toolbar.setTitle(R.string.audit);
        binding.searchBar.setVisibility(View.VISIBLE);
        binding.search.setOnClickListener(v -> search());
        binding.query.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            search();
            return true;
        });
    }

    @Override protected int emptyMessage() { return R.string.empty_audit; }

    private void search() {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(binding.query.getWindowToken(), 0);
        query = binding.query.getText().toString().trim();
        firstPage();
    }

    @Override
    protected Call<Admin.Page<Admin.Event>> pageRequest(int page, int size) {
        return api.audit(query, page, size);
    }

    @Override
    protected void addRow(Admin.Event event) {
        ItemEventBinding row = ItemEventBinding.inflate(getLayoutInflater(), binding.list, true);
        String name = event.staffName == null ? getString(R.string.audit_system) : event.staffName;
        row.author.setText(getString(R.string.audit_title, name, OrderText.localTime(event.createdAt)));
        row.description.setText(event.description);
        row.type.setText(getString(R.string.audit_type, event.eventType, event.entityType));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("query", query);
    }
}
