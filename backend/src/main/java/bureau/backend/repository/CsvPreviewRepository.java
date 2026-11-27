package bureau.backend.repository;

import bureau.backend.domain.CsvPreview;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;

public interface CsvPreviewRepository extends JpaRepository<CsvPreview,UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CsvPreview> findByIdAndOwnerId(UUID id, UUID ownerId);
    @Transactional
    @Modifying @Query("delete from CsvPreview p where p.expiresAt <= :now")
    void removeExpired(Instant now);
}
