package bureau.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import bureau.android.R;
import bureau.android.databinding.ActivityMainBinding;
import bureau.android.databinding.LoginBinding;
import bureau.android.databinding.PasswordFormBinding;
import bureau.android.model.Auth;
import bureau.android.util.PasswordValidator;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private AuthViewModel model;
    private final OnBackPressedCallback back = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            model.cancelPasswordChange();
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        model = new ViewModelProvider(this).get(AuthViewModel.class);
        getOnBackPressedDispatcher().addCallback(this, back);

        binding.login.signIn.setOnClickListener(v -> login());
        binding.menu.analytics.setOnClickListener(v -> startActivity(new Intent(this, AnalyticsActivity.class)));
        binding.menu.staff.setOnClickListener(v -> startActivity(new Intent(this, StaffActivity.class)));
        binding.menu.audit.setOnClickListener(v -> startActivity(new Intent(this, AuditActivity.class)));
        binding.menu.orders.setOnClickListener(v -> startActivity(new Intent(this, OrdersActivity.class)));
        binding.menu.clients.setOnClickListener(v -> startActivity(new Intent(this, ClientsActivity.class)));
        binding.menu.change.setOnClickListener(v -> model.openPasswordForm());
        binding.menu.logout.setOnClickListener(v -> model.logout());
        binding.passwordForm.submit.setOnClickListener(v -> changePassword());
        binding.passwordForm.cancel.setOnClickListener(v -> model.cancelPasswordChange());
        submitOnDone(binding.login.password, this::login);
        submitOnDone(binding.passwordForm.confirmation, this::changePassword);

        model.screen.observe(this, this::show);
        model.message.observe(this, text -> {
            binding.message.setText(text);
            binding.message.setVisibility(text == null ? View.GONE : View.VISIBLE);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (model.screen.getValue() == AuthViewModel.Screen.MENU) showMenu(model.user());
    }

    private void submitOnDone(EditText input, Runnable action) {
        input.setOnEditorActionListener((v, id, event) -> {
            if (id != EditorInfo.IME_ACTION_DONE) return false;
            action.run();
            return true;
        });
    }

    private void login() {
        LoginBinding form = binding.login;
        String email = form.email.getText().toString().trim();
        String password = form.password.getText().toString();
        if (email.isEmpty() || password.isEmpty()) {
            model.message.setValue("Введите почту и пароль.");
            return;
        }
        model.login(email, password);
    }

    private void changePassword() {
        PasswordFormBinding form = binding.passwordForm;
        String current = form.currentPassword.getText().toString();
        String password = form.newPassword.getText().toString();
        if (current.isEmpty()) {
            model.message.setValue("Введите текущий пароль.");
        } else if (!PasswordValidator.valid(password)) {
            model.message.setValue(getString(R.string.password_rules));
        } else if (current.equals(password)) {
            model.message.setValue("Новый пароль должен отличаться от текущего.");
        } else if (!password.equals(form.confirmation.getText().toString())) {
            model.message.setValue("Новые пароли не совпадают.");
        } else {
            model.changePassword(current, password);
        }
    }

    private void show(AuthViewModel.Screen screen) {
        InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(binding.getRoot().getWindowToken(), 0);
        binding.getRoot().scrollTo(0, 0);
        binding.login.getRoot().setVisibility(View.GONE);
        binding.passwordForm.getRoot().setVisibility(View.GONE);
        binding.menu.getRoot().setVisibility(View.GONE);
        binding.progress.setVisibility(View.GONE);
        binding.login.password.setText(null);
        binding.passwordForm.currentPassword.setText(null);
        binding.passwordForm.newPassword.setText(null);
        binding.passwordForm.confirmation.setText(null);
        back.setEnabled(screen == AuthViewModel.Screen.PASSWORD);

        switch (screen) {
            case LOADING -> binding.progress.setVisibility(View.VISIBLE);
            case LOGIN -> binding.login.getRoot().setVisibility(View.VISIBLE);
            case PASSWORD -> {
                boolean required = model.user().passwordChangeRequired;
                binding.passwordForm.instruction.setVisibility(required ? View.VISIBLE : View.GONE);
                binding.passwordForm.cancel.setText(required ? R.string.logout : R.string.cancel);
                binding.passwordForm.getRoot().setVisibility(View.VISIBLE);
            }
            case MENU -> showMenu(model.user());
        }
    }

    private void showMenu(Auth.Profile user) {
        if (user == null) {
            model.screen.setValue(AuthViewModel.Screen.LOGIN);
            return;
        }
        binding.menu.name.setText(user.displayName);
        binding.menu.profileEmail.setText(user.email);
        binding.menu.role.setText(switch (user.role) {
            case ADMIN -> R.string.admin;
            case MANAGER -> R.string.manager;
            case VIEWER -> R.string.viewer;
        });
        int visibility = user.role == Auth.Role.ADMIN ? View.VISIBLE : View.GONE;
        binding.menu.staff.setVisibility(visibility);
        binding.menu.audit.setVisibility(visibility);
        binding.menu.getRoot().setVisibility(View.VISIBLE);
    }
}
