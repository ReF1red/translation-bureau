package bureau.android;

import android.app.Application;

import bureau.android.net.ApiClient;
import bureau.android.security.EncryptedTokenStore;

public class BureauApp extends Application {
    private ApiClient client;

    @Override
    public void onCreate() {
        super.onCreate();
        client = new ApiClient(BuildConfig.API_BASE_URL, new EncryptedTokenStore(this));
    }

    public ApiClient client() {
        return client;
    }
}
