package bureau.backend.domain;

import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name="csv_previews")
public class CsvPreview {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    private UUID ownerId;
    private Instant expiresAt;
    @Column(columnDefinition="text") private String rowsJson;

    protected CsvPreview() {}
    public CsvPreview(UUID ownerId, String rowsJson) {
        this.ownerId = ownerId;
        this.rowsJson = rowsJson;
        this.expiresAt = Instant.now().plus(Duration.ofMinutes(30));
    }
    public UUID getId() { return id; }
    public String getRowsJson() { return rowsJson; }
    public boolean expired() { return !expiresAt.isAfter(Instant.now()); }
}
