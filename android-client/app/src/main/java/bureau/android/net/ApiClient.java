package bureau.android.net;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import bureau.android.model.Auth;
import bureau.android.security.Session;
import bureau.android.security.TokenStore;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    public final Session session;
    public final BureauApi publicApi;
    public final BureauApi api;

    public ApiClient(String baseUrl, TokenStore store) {
        OkHttpClient client = new OkHttpClient.Builder()
                .callTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                        .header("X-Correlation-ID", UUID.randomUUID().toString()).build()))
                .build();
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build();
        publicApi = retrofit.create(BureauApi.class);
        session = new Session(store, publicApi);

        OkHttpClient authorized = client.newBuilder()
                .addInterceptor(chain -> chain.proceed(authorizedRequest(chain.request())))
                .authenticator((route, response) -> {
                    if (response.priorResponse() != null) return null;
                    Request request = response.request();
                    Auth.Profile user = request.tag(Auth.Profile.class);
                    String header = request.header("Authorization");
                    if (user == null || header == null) return null;
                    String token = session.renew(header.substring("Bearer ".length()), user.id);
                    if (token == null) return null;
                    return request.newBuilder().header("Authorization", "Bearer " + token).build();
                })
                .build();
        api = retrofit.newBuilder().client(authorized).build().create(BureauApi.class);
    }

    private Request authorizedRequest(Request request) throws IOException {
        synchronized (session) {
            String token = session.accessToken();
            if (token == null) throw new IOException("Требуется вход.");
            return request.newBuilder()
                    .header("Authorization", "Bearer " + token)
                    .tag(Auth.Profile.class, session.user()).build();
        }
    }
}
