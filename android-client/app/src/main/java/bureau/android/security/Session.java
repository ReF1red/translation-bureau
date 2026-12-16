package bureau.android.security;

import java.io.IOException;

import bureau.android.model.Auth;
import bureau.android.net.BureauApi;
import retrofit2.Response;

public class Session {
    private final TokenStore store;
    private final BureauApi publicApi;
    private String accessToken;
    private volatile Auth.Profile user;

    public Session(TokenStore store, BureauApi publicApi) {
        this.store = store;
        this.publicApi = publicApi;
    }

    public synchronized String accessToken() { return accessToken; }
    public Auth.Profile user() { return user; }

    public synchronized void start(Auth.Tokens tokens) throws IOException {
        if (tokens == null || tokens.accessToken == null || tokens.accessToken.isEmpty()
                || tokens.refreshToken == null || tokens.refreshToken.isEmpty()
                || tokens.user == null || tokens.user.role == null || tokens.user.id == null) {
            throw new IOException("Некорректный ответ сервера.");
        }
        store.save(tokens.refreshToken);
        user = tokens.user;
        accessToken = tokens.accessToken;
    }

    public synchronized boolean restore() throws IOException {
        if (accessToken != null) return true;
        return refresh();
    }

    private boolean refresh() throws IOException {
        try {
            String saved = store.read();
            if (saved == null) {
                clear();
                return false;
            }
            Response<Auth.Tokens> response = publicApi.refresh(new Auth.Refresh(saved)).execute();
            if (!response.isSuccessful()) {
                response.errorBody().close();
                clear();
                return false;
            }
            start(response.body());
            return true;
        } catch (IOException | RuntimeException e) {
            clear();
            throw new IOException("Не удалось восстановить сессию.", e);
        }
    }

    public synchronized String renew(String previous, String userId) throws IOException {
        if (user == null || !user.id.equals(userId)) return null;
        // Другой запрос мог уже обновить токен.
        if (previous.equals(accessToken) && !refresh()) return null;
        return accessToken;
    }

    public synchronized void clear() {
        accessToken = null;
        user = null;
        store.clear();
    }

    public void logout() throws IOException {
        String token;
        synchronized (this) {
            try {
                token = store.read();
            } finally {
                clear();
            }
        }
        if (token != null) {
            Response<Void> response = publicApi.logout(new Auth.Refresh(token)).execute();
            if (!response.isSuccessful()) {
                response.errorBody().close();
                throw new IOException("Не удалось завершить сеанс на сервере.");
            }
        }
    }
}
