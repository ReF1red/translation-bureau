package bureau.backend.security;

import java.nio.charset.StandardCharsets;

public final class PasswordRules {
    private PasswordRules() {}

    public static boolean fitsBCrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public static void check(String password) {
        if (password.isBlank() || password.length() < 4 || !fitsBCrypt(password)) {
            throw new IllegalArgumentException("Пароль должен содержать от 4 символов и занимать не больше 72 байт.");
        }
    }
}
