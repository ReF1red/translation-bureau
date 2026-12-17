package bureau.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.function.Consumer;

import bureau.android.BureauApp;
import bureau.android.model.Auth;
import bureau.android.net.ApiClient;
import bureau.android.net.BureauApi;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public abstract class BureauActivity extends AppCompatActivity {
    private ApiClient client;
    private Call<?> pending;
    protected BureauApi api;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        client = ((BureauApp) getApplication()).client();
        api = client.api;
        checkSession();
    }

    private boolean checkSession() {
        Auth.Profile user = client.session.user();
        if (user != null && !user.passwordChangeRequired) return true;
        if (!isFinishing()) {
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
        }
        return false;
    }

    protected Auth.Profile currentUser() {
        return client.session.user();
    }

    protected boolean admin() {
        Auth.Profile user = client.session.user();
        return user != null && user.role == Auth.Role.ADMIN;
    }

    protected boolean canEdit() {
        Auth.Profile user = client.session.user();
        return user != null && user.role != Auth.Role.VIEWER;
    }

    protected void notice(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    protected void busy(boolean loading) {}

    protected boolean loading() {
        return pending != null;
    }

    protected void failed(int code, String message) {
        notice(message);
    }

    protected <T> void request(Call<T> call, Consumer<T> success) {
        if (pending != null) pending.cancel();
        pending = call;
        busy(true);
        call.enqueue(new Callback<>() {
            private boolean complete() {
                if (call != pending || isFinishing() || isDestroyed()) return false;
                pending = null;
                busy(false);
                return checkSession();
            }

            @Override
            public void onResponse(Call<T> call, Response<T> response) {
                if (!complete()) {
                    if (response.body() instanceof okhttp3.ResponseBody body) body.close();
                    return;
                }
                if (response.isSuccessful()) {
                    success.accept(response.body());
                } else {
                    failed(response.code(), errorMessage(response));
                }
            }

            @Override
            public void onFailure(Call<T> call, Throwable error) {
                if (complete()) failed(0, "Не удалось получить ответ сервера. Проверьте подключение.");
            }
        });
    }

    private String errorMessage(Response<?> response) {
        try (var body = response.errorBody()) {
            JsonObject data = JsonParser.parseString(body.string()).getAsJsonObject();
            if (data.has("message")) return data.get("message").getAsString();
        } catch (IOException | RuntimeException ignored) {
        }
        return "Не удалось выполнить операцию. Код " + response.code();
    }

    @Override
    protected void onDestroy() {
        if (pending != null) pending.cancel();
        super.onDestroy();
    }
}
