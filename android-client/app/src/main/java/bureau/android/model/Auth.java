package bureau.android.model;

public final class Auth {
    private Auth() {}

    public static class Login {
        public final String email;
        public final String password;
        public final String clientType = "NATIVE";

        public Login(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class Refresh {
        public final String refreshToken;

        public Refresh(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static class PasswordChange {
        public final String currentPassword;
        public final String newPassword;

        public PasswordChange(String currentPassword, String newPassword) {
            this.currentPassword = currentPassword;
            this.newPassword = newPassword;
        }
    }

    public static class Tokens {
        public String accessToken;
        public String refreshToken;
        public Profile user;
    }

    public static class Profile {
        public String id;
        public String email;
        public String displayName;
        public Role role;
        public boolean passwordChangeRequired;
    }

    public enum Role { ADMIN, MANAGER, VIEWER }
}
