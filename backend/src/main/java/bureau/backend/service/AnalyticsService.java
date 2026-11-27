package bureau.backend.service;

import bureau.backend.domain.*;
import bureau.backend.repository.AnalyticsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class AnalyticsService {
    private final AnalyticsRepository repository;
    public AnalyticsService(AnalyticsRepository repository) { this.repository = repository; }

    public record ClientCount(long clientId,String name,long count) {}
    public record Summary(long total,long active,long archived,long urgent,double averageWordCount,
                          Collection<ClientCount> byClient, Map<OrderStatus,Long> byStatus,
                          Map<DeadlineState,Long> byDeadlineState) {}

    @Transactional(readOnly=true)
    public Summary summary() {
        long total=0, archived=0, urgent=0, words=0;
        Map<Long,ClientCount> clients = new LinkedHashMap<>();
        Map<OrderStatus,Long> statuses = new EnumMap<>(OrderStatus.class);
        Map<DeadlineState,Long> states = new EnumMap<>(DeadlineState.class);
        for (OrderStatus status : OrderStatus.values()) statuses.put(status,0L);
        for (DeadlineState state : DeadlineState.values()) states.put(state,0L);
        for (var row : repository.counts()) {
            long n = row.getAmount();
            total += n;
            words += row.getWords();
            if (row.getArchived()) archived += n;
            if (row.getUrgent()) urgent += n;
            statuses.merge(row.getStatus(),n,Long::sum);
            states.merge(row.getState(),n,Long::sum);
            clients.compute(row.getClientId(), (id, old) -> new ClientCount(id,row.getClientName(),
                    old == null ? n : old.count()+n));
        }
        return new Summary(total,total-archived,archived,urgent,total == 0 ? 0 : (double)words/total,
                clients.values(),statuses,states);
    }
}
