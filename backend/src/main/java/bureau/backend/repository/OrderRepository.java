package bureau.backend.repository;

import bureau.backend.domain.TranslationOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface OrderRepository extends JpaRepository<TranslationOrder,Long>, JpaSpecificationExecutor<TranslationOrder> {
    Optional<TranslationOrder> findByPublicId(UUID id);
    Optional<TranslationOrder> findByOrderNumber(String number);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<TranslationOrder> findLockedByPublicId(UUID id);
    @Query(value="select nextval('bureau_order_number')", nativeQuery=true)
    long nextNumber();
}
