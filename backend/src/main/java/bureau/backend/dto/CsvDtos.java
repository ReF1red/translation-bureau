package bureau.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.util.*;

public final class CsvDtos {
    private CsvDtos() {}
    public enum Mode { CREATE_ONLY, UPSERT }
    public record RowError(long row, String message) {}
    public record Preview(UUID previewId, int validRows, int invalidRows, List<RowError> errors) {}
    public record Apply(@NotNull UUID previewId) {}
    public record Applied(int created, int updated, int unchanged) {}
    public record PlannedRow(UUID existingId, Long expectedVersion, boolean unchanged, OfficeDtos.OrderInput input) {}
}
