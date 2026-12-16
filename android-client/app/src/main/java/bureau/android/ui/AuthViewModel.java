package bureau.android.ui;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.google.gson.JsonParseException;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import bureau.android.BureauApp;
import bureau.android.model.Auth;
import bureau.android.net.ApiClient;
import bureau.android.security.Session;
import retrofit2.Response;

public class AuthViewModel extends AndroidViewModel {
    enum Screen { LOADING, LOGIN, PASSWORD, MENU }

    final MutableLiveData<Screen> screen = new MutableLiveData<>(Screen.LOADING);
    final MutableLiveData<String> message = new MutableLiveData<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final ApiClient client;
    private final Session session;

    public AuthViewModel(Application app) {
        super(app);
        client = ((BureauApp) app).client();
        session = client.session;
        worker.execute(() -> {
            try {
                session.restore();
                showAccount();
            } catch (IOException e) {
                showLogin("Не удалось восстановить сессию. Войдите снова.");
            }
        });
    }

    Auth.Profile user() {
        return session.user();
    }

    private void showAccount() {
        Auth.Profile user = user();
        if (user == null) {
            showLogin(null);
        } else {
            screen.postValue(user.passwordChangeRequired ? Screen.PASSWORD : Screen.MENU);
        }
    }

    private void showLogin(String text) {
        message.postValue(text);
        screen.postValue(Screen.LOGIN);
    }

    private void loading() {
        message.setValue(null);
        screen.setValue(Screen.LOADING);
    }

    void login(String email, String password) {
        loading();
        worker.execute(() -> {
            try {
                Response<Auth.Tokens> response = client.publicApi.login(new Auth.Login(email, password)).execute();
                if (!response.isSuccessful()) {
                    response.errorBody().close();
                    showLogin(response.code() == 401 ? "Неверная почта или пароль."
                            : "Войти не удалось. Проверьте данные и повторите попытку.");
                    return;
                }
                session.start(response.body());
                showAccount();
            } catch (IOException | JsonParseException e) {
                showLogin("Не удалось выполнить вход. Проверьте подключение к серверу.");
            }
        });
    }

    void openPasswordForm() {
        message.setValue(null);
        screen.setValue(Screen.PASSWORD);
    }

    void cancelPasswordChange() {
        if (user().passwordChangeRequired) {
            logout();
        } else {
            message.setValue(null);
            screen.setValue(Screen.MENU);
        }
    }

    void changePassword(String current, String password) {
        loading();
        worker.execute(() -> {
            try {
                Auth.PasswordChange data = new Auth.PasswordChange(current, password);
                Response<Void> response = client.api.changePassword(data).execute();
                if (response.isSuccessful()) {
                    session.clear();
                    showLogin("Пароль изменён. Войдите с новым паролем.");
                } else {
                    response.errorBody().close();
                    passwordError(response.code() == 401 ? "Неверный текущий пароль."
                            : "Не удалось изменить пароль. Проверьте введённые данные.");
                }
            } catch (IOException e) {
                passwordError("Сервер недоступен. Повторите попытку.");
            }
        });
    }

    private void passwordError(String text) {
        if (user() == null) {
            showLogin("Сессия истекла. Войдите снова.");
        } else {
            message.postValue(text);
            screen.postValue(Screen.PASSWORD);
        }
    }

    void logout() {
        loading();
        worker.execute(() -> {
            try {
                session.logout();
                showLogin(null);
            } catch (IOException e) {
                showLogin("Вы вышли на этом устройстве. Сервер не подтвердил выход.");
            }
        });
    }

    @Override
    protected void onCleared() {
        worker.shutdown();
    }
}
