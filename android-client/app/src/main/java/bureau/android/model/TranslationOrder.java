package bureau.android.model;

import java.math.BigDecimal;
import java.util.List;

public class TranslationOrder {
    public String id;
    public String orderNumber;
    public long clientId;
    public String clientName;
    public String title;
    public String description;
    public String sourceLanguage;
    public String targetLanguage;
    public int wordCount;
    public BigDecimal price;
    public Status status;
    public String deadline;
    public boolean urgent;
    public List<String> tags;
    public DeadlineState deadlineState;
    public boolean archived;
    public long version;
    public String createdAt;
    public String updatedAt;

    public enum Status {
        NEW("Новый"), IN_PROGRESS("В работе"), COMPLETED("Завершён"), CANCELLED("Отменён");

        private final String label;
        Status(String label) { this.label = label; }

        @Override public String toString() { return label; }

        public Status[] allowed() {
            return switch (this) {
                case NEW -> new Status[]{NEW, IN_PROGRESS, CANCELLED};
                case IN_PROGRESS -> new Status[]{IN_PROGRESS, COMPLETED, CANCELLED};
                default -> new Status[]{this};
            };
        }
    }

    public enum DeadlineState {
        ON_TIME("В срок"), OVERDUE("Просрочен"), CLOSED("Закрыт");

        private final String label;
        DeadlineState(String label) { this.label = label; }

        @Override public String toString() { return label; }
    }

    public boolean editable() {
        return !archived && (status == Status.NEW || status == Status.IN_PROGRESS);
    }

    public static class Page {
        public List<TranslationOrder> content;
        public long totalElements;
        public int totalPages;
        public int page;
        public int size;
    }

    public static class Input {
        public String orderNumber;
        public long clientId;
        public String title;
        public String description;
        public String sourceLanguage;
        public String targetLanguage;
        public int wordCount;
        public BigDecimal price;
        public Status status;
        public String deadline;
        public boolean urgent;
        public List<String> tags;
        public Long version;
    }
}
