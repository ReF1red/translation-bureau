package bureau.backend.repository;

import bureau.backend.domain.RefreshSession;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshRepository extends JpaRepository<RefreshSession, String> {
    @Query("select r.staffId from RefreshSession r where r.tokenHash = :hash")
    Optional<UUID> owner(String hash);

    @Modifying
    @Query("delete from RefreshSession r where r.tokenHash = :hash and r.expiresAt > :now")
    int consume(String hash, Instant now);

    @Modifying
    @Query("delete from RefreshSession r where r.tokenHash = :hash")
    void revoke(String hash);

    @Modifying
    @Query("delete from RefreshSession r where r.staffId = :id")
    void revokeAll(UUID id);
}
