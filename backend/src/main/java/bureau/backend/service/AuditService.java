package bureau.backend.service;

import bureau.backend.domain.AuditEvent;
import bureau.backend.dto.AdminDtos;
import bureau.backend.dto.AdminDtos.*;
import bureau.backend.dto.AuthDtos.Profile;
import bureau.backend.filter.CorrelationFilter;
import bureau.backend.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.*;
import java.util.*;

@Service
public class AuditService {
    private final AuditRepository events;
    private final StaffRepository staff;

    public AuditService(AuditRepository events, StaffRepository staff) {
        this.events = events;
        this.staff = staff;
    }

    public void record(String action, String type, UUID entityId, String description) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        UUID actor = auth != null && auth.getPrincipal() instanceof Profile p ? p.id() : null;
        recordAs(actor, action, type, entityId, description);
    }

    public void recordAs(UUID actor, String action, String type, UUID entityId, String description) {
        var request = RequestContextHolder.getRequestAttributes();
        String correlation = request == null ? null : (String) request.getAttribute(CorrelationFilter.HEADER, RequestAttributes.SCOPE_REQUEST);
        events.save(new AuditEvent(actor == null ? null : staff.getReferenceById(actor), action, type, entityId, description, correlation));
    }

    @Transactional(readOnly=true)
    public Results<EventView> list(String q, int page, int size, String sort, Sort.Direction direction) {
        if (!Set.of("createdAt","eventType","entityType").contains(sort))
            throw new IllegalArgumentException("Неизвестное поле сортировки журнала.");
        var paging = AdminDtos.page(page, size, Sort.by(direction,sort).and(Sort.by("id")));
        return Results.from(events.search(q.strip().toLowerCase(Locale.ROOT),paging).map(AuditEvent::view));
    }
}
