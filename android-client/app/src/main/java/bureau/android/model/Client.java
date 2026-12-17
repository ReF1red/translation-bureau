package bureau.android.model;

public class Client {
    public long id;
    public String name;
    public String email;
    public String phone;
    public boolean active;

    @Override
    public String toString() {
        return name + (active ? "" : " (отключён)") + " · " + email;
    }

    public static class Input {
        public String name;
        public String email;
        public String phone;
        public boolean active;
    }
}
