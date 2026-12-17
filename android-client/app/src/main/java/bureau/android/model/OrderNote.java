package bureau.android.model;

public class OrderNote {
    public String id;
    public String authorName;
    public String body;
    public boolean pinned;
    public String createdAt;
    public String updatedAt;

    public static class Input {
        public final String body;
        public final boolean pinned;

        public Input(String body, boolean pinned) {
            this.body = body;
            this.pinned = pinned;
        }
    }
}
