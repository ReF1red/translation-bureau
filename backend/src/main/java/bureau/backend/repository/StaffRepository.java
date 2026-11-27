package bureau.backend.repository;

import bureau.backend.domain.StaffAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;
import java.util.UUID;

public interface StaffRepository extends JpaRepository<StaffAccount, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StaffAccount> findLockedByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StaffAccount> findLockedById(UUID id);
}
