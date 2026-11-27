package bureau.backend.repository;

import bureau.backend.domain.*;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface NoteRepository extends JpaRepository<OrderNote,UUID> {
    @EntityGraph(attributePaths="author")
    List<OrderNote> findByOrderOrderByPinnedDescCreatedAtDescIdAsc(TranslationOrder order);
    Optional<OrderNote> findByIdAndOrder(UUID id, TranslationOrder order);
}
