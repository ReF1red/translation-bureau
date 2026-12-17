package bureau.android.ui;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AlertDialog;

import bureau.android.R;
import bureau.android.databinding.DialogEmployeeBinding;
import bureau.android.databinding.ItemEmployeeBinding;
import bureau.android.model.Admin;
import bureau.android.model.Auth.Role;
import bureau.android.util.PasswordValidator;
import retrofit2.Call;

public class StaffActivity extends AdminActivity<Admin.User> {
    private static final Role[] ROLES = {Role.VIEWER, Role.MANAGER, Role.ADMIN};
    private AlertDialog editor;
    private DialogEmployeeBinding form;

    @Override
    protected void setup(Bundle state) {
        binding.create.setVisibility(View.VISIBLE);
        binding.create.setOnClickListener(v -> edit(null, false));
    }

    @Override protected int emptyMessage() { return R.string.empty_staff; }

    @Override
    protected Call<Admin.Page<Admin.User>> pageRequest(int page, int size) {
        return api.users(page, size);
    }

    private int roleName(Role role) {
        return switch (role) {
            case ADMIN -> R.string.admin;
            case MANAGER -> R.string.manager;
            case VIEWER -> R.string.viewer;
        };
    }

    @Override
    protected void addRow(Admin.User user) {
        ItemEmployeeBinding row = ItemEmployeeBinding.inflate(getLayoutInflater(), binding.list, true);
        row.name.setText(user.displayName);
        row.email.setText(user.email);
        row.role.setText(roleName(user.role));
        row.active.setText(user.active ? R.string.active : R.string.disabled);
        row.temporary.setVisibility(user.passwordChangeRequired ? View.VISIBLE : View.GONE);
        row.edit.setOnClickListener(v -> edit(user, false));
        row.resetPassword.setVisibility(user.id.equals(currentUser().id) ? View.GONE : View.VISIBLE);
        row.resetPassword.setOnClickListener(v -> edit(user, true));
    }

    private void edit(Admin.User user, boolean reset) {
        if (!admin() || loading()) return;
        form = DialogEmployeeBinding.inflate(getLayoutInflater());
        form.details.setVisibility(reset ? View.GONE : View.VISIBLE);
        form.target.setVisibility(reset ? View.VISIBLE : View.GONE);
        form.passwordField.setVisibility(user == null || reset ? View.VISIBLE : View.GONE);
        form.active.setVisibility(user == null ? View.GONE : View.VISIBLE);
        ArrayAdapter<String> roles = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item);
        for (Role role : ROLES) roles.add(getString(roleName(role)));
        form.role.setAdapter(roles);
        if (user != null) {
            form.target.setText(user.email);
            form.name.setText(user.displayName);
            form.email.setText(user.email);
            form.active.setChecked(user.active);
            for (int i = 0; i < ROLES.length; i++) {
                if (ROLES[i] == user.role) form.role.setSelection(i);
            }
            boolean self = user.id.equals(currentUser().id);
            form.active.setEnabled(!self);
            form.role.setEnabled(!self);
        }

        int title = reset ? R.string.reset_password : user == null ? R.string.new_employee : R.string.edit_employee;
        editor = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(form.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(reset ? R.string.reset_password : R.string.save, null)
                .show();
        editor.setOnDismissListener(d -> {
            editor = null;
            form = null;
        });
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> save(user, reset));
    }

    private void save(Admin.User user, boolean reset) {
        Admin.UserInput data = new Admin.UserInput();
        if (!reset) {
            data.displayName = form.name.getText().toString().trim();
            data.email = form.email.getText().toString().trim();
            data.role = ROLES[form.role.getSelectedItemPosition()];
            if (user != null) data.active = form.active.isChecked();
            if (data.displayName.isEmpty()) {
                form.name.setError("Укажите имя сотрудника.");
                return;
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(data.email).matches()) {
                form.email.setError("Проверьте почту.");
                return;
            }
        }
        if (user == null || reset) {
            data.temporaryPassword = form.password.getText().toString();
            if (!PasswordValidator.valid(data.temporaryPassword)) {
                form.password.setError(getString(R.string.password_rules));
                return;
            }
        }
        if (reset) {
            request(api.resetPassword(user.id, new Admin.Reset(data.temporaryPassword)), ignored -> {
                editor.dismiss();
                notice("Установлен временный пароль.");
                load();
            });
            return;
        }
        request(user == null ? api.createUser(data) : api.updateUser(user.id, data), saved -> {
            editor.dismiss();
            if (saved.id.equals(currentUser().id)) {
                currentUser().displayName = saved.displayName;
                if (!saved.email.equals(currentUser().email)) {
                    notice("Почта изменена. Войдите снова с новым адресом.");
                    load();
                    return;
                }
            }
            notice(user == null ? "Сотрудник создан." : "Данные сохранены.");
            if (user == null) firstPage();
            else load();
        });
    }

    @Override
    protected void busy(boolean loading) {
        super.busy(loading);
        if (editor == null) return;
        editor.setCancelable(!loading);
        editor.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!loading);
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!loading);
    }

    @Override
    protected void failed(int code, String message) {
        if (editor == null || code == 403) {
            super.failed(code, message);
        } else {
            form.error.setText(message);
            form.error.setVisibility(View.VISIBLE);
        }
    }
}
