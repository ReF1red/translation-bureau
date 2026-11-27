package bureau.backend.repository;

import bureau.backend.domain.*;
import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface AnalyticsRepository extends Repository<TranslationOrder,Long> {
    interface Counts {
        long getClientId();
        String getClientName();
        OrderStatus getStatus();
        DeadlineState getState();
        boolean getArchived();
        boolean getUrgent();
        long getAmount();
        long getWords();
    }

    @Query("""
        select c.id as clientId, c.name as clientName, o.status as status, o.deadlineState as state,
               o.archived as archived, o.urgent as urgent, count(o) as amount, sum(o.wordCount) as words
        from TranslationOrder o join o.client c
        group by c.id, c.name, o.status, o.deadlineState, o.archived, o.urgent
        order by c.name,c.id
        """)
    List<Counts> counts();
}
