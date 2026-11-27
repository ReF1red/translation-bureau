package bureau.backend.repository;

import bureau.backend.domain.AuditEvent;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.UUID;

public interface AuditRepository extends JpaRepository<AuditEvent,UUID> {
    @EntityGraph(attributePaths="staff")
    @Query("""
        select a from AuditEvent a left join a.staff u
        where :q = '' or locate(:q,lower(a.description)) > 0 or locate(:q,lower(a.eventType)) > 0
          or locate(:q,lower(a.entityType)) > 0 or locate(:q,lower(u.displayName)) > 0
          or locate(:q,lower(u.email)) > 0 or locate(:q,lower(a.correlationId)) > 0
          or locate(:q,cast(a.entityId as string)) > 0
        """)
    Page<AuditEvent> search(String q, Pageable pageable);
}
