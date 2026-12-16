package bureau.android.util;

import java.nio.charset.StandardCharsets;

public final class PasswordValidator {
    private PasswordValidator() {}

    public static boolean valid(String password) {
        return password != null && password.length() >= 4
                && !password.chars().allMatch(Character::isWhitespace)
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
