package bureau.backend.domain;

import bureau.backend.dto.OfficeDtos.OrderInput;
import jakarta.persistence.*;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.BatchSize;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "translation_orders")
public class TranslationOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private UUID publicId;
    @Column(nullable = false, unique = true, length = 40, updatable = false)
    private String orderNumber;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id")
    private Client client;
    private String title;
    private String description;
    private String sourceLanguage;
    private String targetLanguage;
    private int wordCount;
    @Column(precision = 12, scale = 2)
    private BigDecimal price;
    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.NEW;
    private LocalDate deadline;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private boolean urgent;
    private boolean archived;
    @Version private long version;

    @Formula("case when status in ('COMPLETED','CANCELLED') then 'CLOSED' when deadline < current_date then 'OVERDUE' else 'ON_TIME' end")
    @Enumerated(EnumType.STRING)
    private DeadlineState deadlineState;

    @ElementCollection
    @CollectionTable(name = "order_tags", joinColumns = @JoinColumn(name = "order_id"))
    @Column(name = "tag")
    @BatchSize(size = 50)
    private Set<String> tags = new TreeSet<>();

    protected TranslationOrder() {}
    public TranslationOrder(String number) { orderNumber = number; }
    @PrePersist
    private void onCreate() {
        publicId = UUID.randomUUID();
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }
    @PreUpdate
    private void onUpdate() { updatedAt = LocalDateTime.now(); }

    public void fill(OrderInput data, Client client, Set<String> labels) {
        this.client = client;
        title = data.title().strip();
        description = data.description() == null ? "" : data.description().strip();
        sourceLanguage = data.sourceLanguage().strip();
        targetLanguage = data.targetLanguage().strip();
        wordCount = data.wordCount();
        price = data.price();
        deadline = data.deadline();
        urgent = data.urgent();
        if (data.status() != null) status = data.status();
        if (!tags.equals(labels)) {
            tags.clear();
            tags.addAll(labels);
        }
    }

    public void checkStatus(OrderStatus next) {
        if (next == status) return;
        boolean allowed = switch (status) {
            case NEW -> next == OrderStatus.IN_PROGRESS || next == OrderStatus.CANCELLED;
            case IN_PROGRESS -> next == OrderStatus.COMPLETED || next == OrderStatus.CANCELLED;
            default -> false;
        };
        if (!allowed) throw new IllegalArgumentException("Недопустимый переход статуса.");
    }

    public void changeStatus(OrderStatus next) {
        checkStatus(next);
        status = next;
    }

    public boolean finished() { return status == OrderStatus.COMPLETED || status == OrderStatus.CANCELLED; }
    public void setArchived(boolean archived) { this.archived = archived; }
    public void addTag(String tag) { tags.add(tag); }
    public void removeTag(String tag) { tags.remove(tag); }
    public Long getId() { return id; }
    public UUID getPublicId() { return publicId; }
    public String getOrderNumber() { return orderNumber; }
    public Client getClient() { return client; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getSourceLanguage() { return sourceLanguage; }
    public String getTargetLanguage() { return targetLanguage; }
    public int getWordCount() { return wordCount; }
    public BigDecimal getPrice() { return price; }
    public OrderStatus getStatus() { return status; }
    public LocalDate getDeadline() { return deadline; }
    public Set<String> getTags() { return Collections.unmodifiableSet(tags); }
    public boolean isUrgent() { return urgent; }
    public boolean isArchived() { return archived; }
    public DeadlineState getDeadlineState() { return deadlineState; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
