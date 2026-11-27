package bureau.backend.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_sessions")
public class RefreshSession {
    @Id
    private String tokenHash;
    private UUID staffId;
    private Instant expiresAt;

    protected RefreshSession() {}

    public RefreshSession(String tokenHash, UUID staffId, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.staffId = staffId;
        this.expiresAt = expiresAt;
    }
}
