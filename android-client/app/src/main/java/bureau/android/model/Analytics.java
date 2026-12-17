package bureau.android.model;

import java.util.List;
import java.util.Map;

public class Analytics {
    public long total;
    public long active;
    public long archived;
    public long urgent;
    public double averageWordCount;
    public List<ClientCount> byClient;
    public Map<TranslationOrder.Status, Long> byStatus;
    public Map<TranslationOrder.DeadlineState, Long> byDeadlineState;

    public static class ClientCount {
        public long clientId;
        public String name;
        public long count;
    }
}
