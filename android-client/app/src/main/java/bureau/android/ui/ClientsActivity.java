package bureau.android.ui;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;

import androidx.appcompat.app.AlertDialog;

import bureau.android.R;
import bureau.android.databinding.ActivityClientsBinding;
import bureau.android.databinding.DialogClientBinding;
import bureau.android.model.Client;
import bureau.android.ui.adapter.ClientAdapter;

public class ClientsActivity extends BureauActivity {
    private ActivityClientsBinding binding;
    private ClientAdapter adapter;
    private AlertDialog editor;
    private DialogClientBinding form;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (isFinishing()) return;
        binding = ActivityClientsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());
        adapter = new ClientAdapter(admin() ? this::edit : null);
        binding.list.setAdapter(adapter);
        binding.create.setVisibility(admin() ? View.VISIBLE : View.GONE);
        binding.create.setOnClickListener(v -> edit(null));
        binding.refresh.setOnRefreshListener(this::load);
        load();
    }

    private void load() {
        binding.message.setVisibility(View.GONE);
        request(api.clients(), clients -> {
            binding.create.setVisibility(admin() ? View.VISIBLE : View.GONE);
            adapter.submit(clients);
            if (clients.isEmpty()) {
                binding.message.setText(R.string.no_clients);
                binding.message.setVisibility(View.VISIBLE);
            }
        });
    }

    private void edit(Client client) {
        if (!admin()) return;
        form = DialogClientBinding.inflate(getLayoutInflater());
        form.active.setChecked(client == null || client.active);
        if (client != null) {
            form.name.setText(client.name);
            form.email.setText(client.email);
            form.phone.setText(client.phone);
        }
        editor = new AlertDialog.Builder(this)
                .setTitle(client == null ? R.string.create_client : R.string.edit_client)
                .setView(form.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .show();
        editor.setOnDismissListener(dialog -> {
            editor = null;
            form = null;
        });
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> save(client));
    }

    private void save(Client client) {
        Client.Input data = new Client.Input();
        data.name = form.name.getText().toString().trim();
        data.email = form.email.getText().toString().trim();
        data.phone = form.phone.getText().toString().trim();
        data.active = form.active.isChecked();
        if (data.name.isEmpty()) {
            form.name.setError("Укажите ФИО или название.");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(data.email).matches()) {
            form.email.setError("Проверьте почту.");
            return;
        }
        request(client == null ? api.createClient(data) : api.updateClient(client.id, data), saved -> {
            editor.dismiss();
            editor = null;
            load();
        });
    }

    @Override
    protected void busy(boolean loading) {
        binding.refresh.setRefreshing(loading && editor == null);
        binding.create.setEnabled(!loading);
        binding.list.setVisibility(loading && editor == null ? View.INVISIBLE : View.VISIBLE);
        if (editor != null) {
            editor.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!loading);
            editor.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!loading);
            editor.setCancelable(!loading);
        }
    }

    @Override
    protected void failed(int code, String message) {
        if (editor != null) {
            form.error.setText(code == 409 ? "Такая почта уже занята." : message);
            form.error.setVisibility(View.VISIBLE);
        } else {
            adapter.submit(java.util.Collections.emptyList());
            binding.message.setText(message);
            binding.message.setVisibility(View.VISIBLE);
        }
    }
}
