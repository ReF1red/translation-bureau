package bureau.backend.error;

public class InvalidLogin extends RuntimeException {
    public InvalidLogin() { super("Неверные данные для входа или сессия истекла."); }
}
