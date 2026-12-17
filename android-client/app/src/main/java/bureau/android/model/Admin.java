package bureau.android.model;

import java.util.List;

public final class Admin {
    private Admin() {}

    public static class Page<T> {
        public List<T> content;
        public int page;
        public int totalPages;
        public long totalElements;
    }

    public static class User {
        public String id;
        public String displayName;
        public String email;
        public Auth.Role role;
        public boolean active;
        public boolean passwordChangeRequired;
    }

    public static class UserInput {
        public String displayName;
        public String email;
        public Auth.Role role;
        public Boolean active;
        public String temporaryPassword;
    }

    public static class Reset {
        public final String temporaryPassword;
        public Reset(String temporaryPassword) { this.temporaryPassword = temporaryPassword; }
    }

    public static class Event {
        public String staffName;
        public String eventType;
        public String entityType;
        public String entityId;
        public String createdAt;
        public String description;
        public String correlationId;
    }
}
