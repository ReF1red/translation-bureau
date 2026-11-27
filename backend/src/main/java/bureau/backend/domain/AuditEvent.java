package bureau.backend.domain;

import bureau.backend.dto.AdminDtos.EventView;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="audit_events")
public class AuditEvent {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="staff_id") private StaffAccount staff;
    private String eventType;
    private String entityType;
    private UUID entityId;
    private String correlationId;
    private String description;
    private Instant createdAt;

    protected AuditEvent() {}
    public AuditEvent(StaffAccount staff, String eventType, String entityType, UUID entityId, String description, String correlationId) {
        this.staff = staff;
        this.eventType = eventType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.description = description;
        this.correlationId = correlationId;
        this.createdAt = Instant.now();
    }
    public EventView view() {
        return new EventView(id, staff == null ? null : staff.getId(), staff == null ? null : staff.getDisplayName(),
                eventType, entityType, entityId, createdAt, description, correlationId);
    }
}
