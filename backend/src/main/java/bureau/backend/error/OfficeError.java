package bureau.backend.error;

import org.springframework.http.HttpStatus;

public class OfficeError extends RuntimeException {
    private final HttpStatus status;

    private OfficeError(HttpStatus status, String message) { super(message); this.status = status; }
    public static OfficeError missing(String message) { return new OfficeError(HttpStatus.NOT_FOUND, message); }
    public static OfficeError conflict(String message) { return new OfficeError(HttpStatus.CONFLICT, message); }
    public HttpStatus status() { return status; }
}
