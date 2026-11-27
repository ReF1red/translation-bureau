package bureau.backend.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="order_notes")
public class OrderNote {
    @Id @GeneratedValue(strategy=GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="order_id")
    private TranslationOrder order;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="author_id")
    private StaffAccount author;
    private String body;
    private boolean pinned;
    private Instant createdAt;
    private Instant updatedAt;

    protected OrderNote() {}
    public OrderNote(TranslationOrder order, StaffAccount author) {
        this.order = order;
        this.author = author;
        this.createdAt = Instant.now();
    }
    public void edit(String body, boolean pinned) {
        this.body = body.strip();
        this.pinned = pinned;
        updatedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public StaffAccount getAuthor() { return author; }
    public String getBody() { return body; }
    public boolean isPinned() { return pinned; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
