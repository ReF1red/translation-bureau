package bureau.android.security;

import java.io.IOException;

public interface TokenStore {
    String read() throws IOException;
    void save(String token) throws IOException;
    void clear();
}
