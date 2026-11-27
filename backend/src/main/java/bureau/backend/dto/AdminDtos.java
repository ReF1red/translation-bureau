package bureau.backend.dto;

import bureau.backend.domain.*;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.*;
import java.time.Instant;
import java.util.*;

public final class AdminDtos {
    private AdminDtos() {}

    public record NewUser(@NotBlank @Size(max=100) String displayName, @NotBlank @Email @Size(max=254) String email,
                          @NotNull Role role, @NotBlank @Size(min=4,max=72) String temporaryPassword) {}
    public record EditUser(@NotBlank @Size(max=100) String displayName, @NotBlank @Email @Size(max=254) String email,
                           @NotNull Role role, @NotNull Boolean active) {}
    public record Reset(@NotBlank @Size(min=4,max=72) String temporaryPassword) {}
    public record UserView(UUID id, String displayName, String email, Role role, boolean active, boolean passwordChangeRequired) {
        public static UserView from(StaffAccount u) {
            return new UserView(u.getId(), u.getDisplayName(), u.getEmail(), u.getRole(), u.isActive(), u.isTemporaryPassword());
        }
    }
    public record EventView(UUID id, UUID staffId, String staffName, String eventType, String entityType,
                            UUID entityId, Instant createdAt, String description, String correlationId) {}
    public record Results<T>(List<T> content, long totalElements, int totalPages, int page, int size) {
        public static <T> Results<T> from(Page<T> source) {
            return new Results<>(source.getContent(), source.getTotalElements(), source.getTotalPages(), source.getNumber(), source.getSize());
        }
    }
    public static Pageable page(int page, int size, Sort sort) {
        if (page < 0 || size < 1 || size > 100 || (long)page * size > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Страницы начинаются с 0, размер от 1 до 100.");
        return PageRequest.of(page, size, sort);
    }
}
