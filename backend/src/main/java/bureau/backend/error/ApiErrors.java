package bureau.backend.error;

import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(OfficeError.class)
    public ResponseEntity<?> office(OfficeError error) {
        return ResponseEntity.status(error.status()).body(Map.of("message", error.getMessage()));
    }

    @ExceptionHandler({org.springframework.dao.DataIntegrityViolationException.class,
                       org.springframework.dao.OptimisticLockingFailureException.class})
    public ResponseEntity<?> conflict() {
        return ResponseEntity.status(409).body(Map.of("message", "Запись изменилась или значение уже занято."));
    }

    @ExceptionHandler(InvalidLogin.class)
    public ResponseEntity<?> unauthorized(InvalidLogin e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
                       org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
                       org.springframework.web.bind.MissingServletRequestParameterException.class,
                       org.springframework.web.multipart.support.MissingServletRequestPartException.class})
    public ResponseEntity<?> invalidRequest() {
        return ResponseEntity.badRequest().body(Map.of("message", "Проверьте поля запроса."));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> invalidValue(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }
}
