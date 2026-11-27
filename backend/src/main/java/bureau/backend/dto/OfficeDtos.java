package bureau.backend.dto;

import bureau.backend.domain.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class OfficeDtos {
    private OfficeDtos() {}

    public record ClientInput(@NotBlank @Size(max=64) String name, @NotBlank @Email @Size(max=64) String email,
                              @Size(max=30) String phone, Boolean active) {}
    public record ClientView(long id, String name, String email, String phone, boolean active) {}
    public record OrderInput(@Size(max=40) String orderNumber, @NotNull @Positive Long clientId,
                             @NotBlank @Size(max=200) String title, String description,
                             @NotBlank @Size(max=50) String sourceLanguage, @NotBlank @Size(max=50) String targetLanguage,
                             @NotNull @Positive Integer wordCount,
                             @NotNull @PositiveOrZero @Digits(integer=10, fraction=2) BigDecimal price,
                             OrderStatus status, @NotNull LocalDate deadline, boolean urgent,
                             Set<@NotBlank @Size(max=64) String> tags, @PositiveOrZero Long version) {}
    public record OrderView(UUID id, String orderNumber, long clientId, String clientName, String title,
                            String description, String sourceLanguage, String targetLanguage, int wordCount,
                            BigDecimal price, OrderStatus status, LocalDate deadline, boolean urgent, Set<String> tags,
                            DeadlineState deadlineState, boolean archived, long version,
                            LocalDateTime createdAt, LocalDateTime updatedAt) {}
    public record OrdersPage(List<OrderView> content, long totalElements, int totalPages, int page, int size) {}
    public record NoteInput(@NotBlank @Size(max=4000) String body, boolean pinned) {}
    public record NoteView(UUID id, UUID authorId, String authorName, String body, boolean pinned,
                           Instant createdAt, Instant updatedAt) {}
    public enum Action { ARCHIVE, RESTORE, CHANGE_STATUS, ADD_TAG, REMOVE_TAG }
    public record BulkInput(@NotEmpty @Size(max=200) List<@NotNull UUID> ids, @NotNull Action action,
                            OrderStatus status, @Size(max=64) String tag) {}
    public record BulkResult(List<UUID> succeeded, Map<UUID,String> errors) {}
}
