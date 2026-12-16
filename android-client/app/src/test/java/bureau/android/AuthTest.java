package bureau.android;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.google.gson.Gson;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import bureau.android.model.Auth;
import bureau.android.net.ApiClient;
import bureau.android.security.TokenStore;
import bureau.android.util.PasswordValidator;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import retrofit2.Response;

import static org.junit.Assert.*;

public class AuthTest {
    private final MockWebServer server = new MockWebServer();
    private final TestStore store = new TestStore();
    private ApiClient client;

    private static class TestStore implements TokenStore {
        String token;
        public void save(String value) { token = value; }
        public String read() { return token; }
        public void clear() { token = null; }
    }

    @Before
    public void setUp() throws IOException {
        server.start();
        client = new ApiClient(server.url("/api/").toString(), store);
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    public void passwordLimitsMatchServer() {
        assertFalse(PasswordValidator.valid("abc"));
        assertFalse(PasswordValidator.valid("    "));
        assertFalse(PasswordValidator.valid("\u2003\u2003\u2003\u2003"));
        assertTrue(PasswordValidator.valid("тест"));
        assertTrue(PasswordValidator.valid("я".repeat(36)));
        assertFalse(PasswordValidator.valid("я".repeat(37)));
    }

    @Test
    public void nativeLoginAndLogout() throws Exception {
        server.enqueue(tokens());
        server.enqueue(new MockResponse().setResponseCode(204));
        Auth.Login data = new Auth.Login("user@example.org", "test-value");
        client.session.start(client.publicApi.login(data).execute().body());
        RecordedRequest login = server.takeRequest();
        assertEquals("/api/auth/login", login.getPath());
        assertTrue(login.getBody().readUtf8().contains("\"clientType\":\"NATIVE\""));
        assertNull(login.getHeader("Authorization"));
        assertTrue(client.session.user().passwordChangeRequired);
        assertEquals("second", store.read());
        client.session.logout();
        assertEquals("/api/auth/logout", server.takeRequest().getPath());
        assertNull(client.session.user());
        assertNull(store.read());
    }

    @Test
    public void expiredAccessIsRetriedOnlyOnce() throws Exception {
        store.save("first");
        server.enqueue(tokens());
        assertTrue(client.session.restore());
        server.takeRequest();
        server.enqueue(new MockResponse().setResponseCode(401));
        server.enqueue(tokens().setBody(body("new-access", "third")));
        server.enqueue(new MockResponse().setResponseCode(401));

        Response<Auth.Profile> result = client.api.me().execute();
        assertEquals(401, result.code());
        result.errorBody().close();
        assertEquals(4, server.getRequestCount());
        RecordedRequest original = server.takeRequest();
        assertEquals("Bearer sample", original.getHeader("Authorization"));
        RecordedRequest refresh = server.takeRequest();
        assertEquals("/api/auth/refresh", refresh.getPath());
        assertNull(refresh.getHeader("Authorization"));
        assertTrue(refresh.getBody().readUtf8().contains("second"));
        RecordedRequest retry = server.takeRequest();
        assertEquals("Bearer new-access", retry.getHeader("Authorization"));
        assertNotNull(original.getHeader("X-Correlation-ID"));
        assertEquals(original.getHeader("X-Correlation-ID"), retry.getHeader("X-Correlation-ID"));
        assertEquals("third", store.read());
    }

    @Test
    public void twoRequestsShareOneRefresh() throws Exception {
        client.session.start(new Gson().fromJson(body("old", "first"), Auth.Tokens.class));
        CountDownLatch sent = new CountDownLatch(2);
        AtomicInteger refreshes = new AtomicInteger();
        server.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) throws InterruptedException {
                if ("/api/auth/refresh".equals(request.getPath())) {
                    refreshes.incrementAndGet();
                    return tokens();
                }
                if ("Bearer old".equals(request.getHeader("Authorization"))) {
                    sent.countDown();
                    if (!sent.await(5, TimeUnit.SECONDS)) return new MockResponse().setResponseCode(500);
                    return new MockResponse().setResponseCode(401);
                }
                return new MockResponse().setBody("{}");
            }
        });
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> client.api.me().execute().code());
            var second = pool.submit(() -> client.api.me().execute().code());
            assertEquals(200, (int) first.get(10, TimeUnit.SECONDS));
            assertEquals(200, (int) second.get(10, TimeUnit.SECONDS));
            assertEquals(1, refreshes.get());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void failedRefreshClearsSession() throws Exception {
        store.save("first");
        server.enqueue(tokens());
        assertTrue(client.session.restore());
        server.enqueue(new MockResponse().setResponseCode(401));
        server.enqueue(new MockResponse().setResponseCode(401));
        client.api.me().execute().errorBody().close();
        assertNull(client.session.user());
        assertNull(client.session.accessToken());
        assertNull(store.read());
        assertFalse(client.session.restore());
    }

    private MockResponse tokens() {
        return new MockResponse().setBody(body("sample", "second"));
    }

    private String body(String access, String refresh) {
        return "{\"accessToken\":\"" + access + "\",\"refreshToken\":\"" + refresh
                + "\",\"user\":{\"id\":\"1\",\"role\":\"ADMIN\",\"passwordChangeRequired\":true}}";
    }
}
