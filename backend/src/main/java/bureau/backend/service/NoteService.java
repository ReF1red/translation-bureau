package bureau.backend.service;

import bureau.backend.domain.*;
import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.error.OfficeError;
import bureau.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@Transactional
public class NoteService {
    private final OrderService orders;
    private final NoteRepository notes;
    private final StaffRepository staff;

    private final AuditService audit;

    public NoteService(OrderService orders, NoteRepository notes, StaffRepository staff, AuditService audit) {
        this.audit = audit;
        this.orders = orders;
        this.notes = notes;
        this.staff = staff;
    }
    @Transactional(readOnly=true)
    public List<NoteView> history(UUID id) {
        return notes.findByOrderOrderByPinnedDescCreatedAtDescIdAsc(orders.require(id)).stream().map(this::view).toList();
    }
    public NoteView save(UUID id, UUID noteId, UUID authorId, NoteInput input) {
        TranslationOrder order = writableOrder(id);
        OrderNote note = noteId == null ? new OrderNote(order,staff.getReferenceById(authorId)) : require(noteId,order);
        note.edit(input.body(),input.pinned());
        notes.save(note);
        audit.record(noteId == null ? "NOTE_CREATE" : "NOTE_EDIT","NOTE",note.getId(),order.getOrderNumber());
        return view(note);
    }
    public void delete(UUID id, UUID noteId) {
        TranslationOrder order = writableOrder(id);
        notes.delete(require(noteId,order));
        audit.record("NOTE_DELETE","NOTE",noteId,order.getOrderNumber());
    }
    private TranslationOrder writableOrder(UUID id) {
        TranslationOrder order = orders.locked(id);
        if (order.isArchived()) throw OfficeError.conflict("Сначала восстановите заказ.");
        return order;
    }
    private OrderNote require(UUID id, TranslationOrder order) {
        return notes.findByIdAndOrder(id,order).orElseThrow(() -> OfficeError.missing("Заметка заказа не найдена."));
    }
    private NoteView view(OrderNote n) {
        return new NoteView(n.getId(),n.getAuthor().getId(),n.getAuthor().getDisplayName(),n.getBody(),n.isPinned(),
                n.getCreatedAt(),n.getUpdatedAt());
    }
}
