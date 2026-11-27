package bureau.backend.service;

import bureau.backend.domain.*;
import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.dto.CsvDtos.*;
import bureau.backend.error.OfficeError;
import bureau.backend.filter.OrderFilter;
import bureau.backend.repository.OrderRepository;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
@Transactional
public class OrderService {
    private final OrderRepository orders;
    private final ClientService clients;
    private final EntityManager em;
    private final AuditService audit;

    public OrderService(OrderRepository orders, ClientService clients, EntityManager em, AuditService audit) {
        this.audit = audit;
        this.orders = orders;
        this.clients = clients;
        this.em = em;
    }

    @Transactional(readOnly=true)
    public OrdersPage list(OrderFilter filter, Sort sort, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (long)page * size > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Номер страницы начинается с 0, размер от 1 до 100.");
        var result = orders.findAll(filter.specification(), PageRequest.of(page, size, sort));
        return new OrdersPage(result.map(this::view).getContent(), result.getTotalElements(),
                result.getTotalPages(), page, size);
    }

    @Transactional(readOnly=true)
    public OrderView get(UUID id) { return view(require(id)); }

    TranslationOrder require(UUID id) {
        return orders.findByPublicId(id).orElseThrow(() -> OfficeError.missing("Заказ не найден."));
    }
    TranslationOrder locked(UUID id) {
        return orders.findLockedByPublicId(id).orElseThrow(() -> OfficeError.missing("Заказ не найден."));
    }

    public OrderView create(OrderInput input) {
        Client client = validate(input, null);
        String number = input.orderNumber();
        if (number == null || number.isBlank()) {
            do { number = "TR-" + orders.nextNumber(); }
            while (orders.findByOrderNumber(number).isPresent());
        } else {
            number = number.strip();
            if (orders.findByOrderNumber(number).isPresent()) throw OfficeError.conflict("Номер заказа уже занят.");
        }
        TranslationOrder order = new TranslationOrder(number);
        order.fill(input, client, tags(input));
        var result = save(order);
        audit.record("ORDER_CREATE","ORDER",result.id(),"Создан заказ " + result.orderNumber());
        return result;
    }

    public OrderView update(UUID id, OrderInput input) {
        TranslationOrder order = locked(id);
        if (input.version() == null) throw new IllegalArgumentException("Укажите version заказа.");
        version(order,input.version());
        Client client = validate(input,order);
        order.fill(input,client,tags(input));
        var result = save(order);
        audit.record("ORDER_EDIT","ORDER",id,"Изменён заказ " + result.orderNumber());
        return result;
    }

    @Transactional(readOnly=true)
    public PlannedRow planImport(OrderInput input, Mode mode) {
        TranslationOrder old = orders.findByOrderNumber(input.orderNumber()).orElse(null);
        if (old == null) {
            validate(input,null);
            return new PlannedRow(null,null,false,input);
        }
        if (mode == Mode.CREATE_ONLY) throw OfficeError.conflict("Номер заказа уже существует.");
        boolean same = old.getClient().getId().equals(input.clientId())
                && old.getTitle().equals(input.title().strip())
                && Objects.toString(old.getDescription(),"").equals(input.description().strip())
                && old.getSourceLanguage().equals(input.sourceLanguage().strip())
                && old.getTargetLanguage().equals(input.targetLanguage().strip())
                && old.getWordCount() == input.wordCount() && old.getPrice().compareTo(input.price()) == 0
                && old.getStatus() == input.status() && old.getDeadline().equals(input.deadline())
                && old.isUrgent() == input.urgent() && old.getTags().equals(tags(input));
        if (!same) validate(input,old);
        OrderInput versioned = new OrderInput(input.orderNumber(),input.clientId(),input.title(),input.description(),
                input.sourceLanguage(),input.targetLanguage(),input.wordCount(),input.price(),input.status(),
                input.deadline(),input.urgent(),input.tags(),old.getVersion());
        return new PlannedRow(old.getPublicId(),old.getVersion(),same,versioned);
    }

    Client validate(OrderInput input, TranslationOrder order) {
        if (input.sourceLanguage().strip().equalsIgnoreCase(input.targetLanguage().strip()))
            throw new IllegalArgumentException("Языки должны различаться.");
        tags(input);
        Client client = clients.require(input.clientId());
        if (!client.isActive() && (order == null || !client.getId().equals(order.getClient().getId())))
            throw new IllegalArgumentException("Нельзя назначить отключённого клиента.");
        if (order == null) {
            if (input.status() != null && input.status() != OrderStatus.NEW)
                throw new IllegalArgumentException("Начальный статус заказа NEW.");
        } else {
            editable(order);
            if (input.orderNumber() != null && !input.orderNumber().strip().equals(order.getOrderNumber()))
                throw new IllegalArgumentException("Номер заказа нельзя менять.");
            if (input.status() != null) order.checkStatus(input.status());
        }
        if ((order == null || !input.deadline().equals(order.getDeadline())) && input.deadline().isBefore(LocalDate.now()))
            throw new IllegalArgumentException("Новый срок не может быть в прошлом.");
        return client;
    }

    private Set<String> tags(OrderInput input) {
        Set<String> result = new TreeSet<>();
        if (input.tags() != null) for (String tag : input.tags()) result.add(cleanTag(tag));
        return result;
    }
    private String cleanTag(String tag) {
        if (tag == null || tag.isBlank() || tag.length() > 64 || tag.contains("|"))
            throw new IllegalArgumentException("Тег должен содержать 1–64 символа без вертикальной черты.");
        return tag.strip();
    }
    private void editable(TranslationOrder order) {
        if (order.isArchived() || order.finished()) throw OfficeError.conflict("Заказ закрыт или архивирован.");
    }
    private void version(TranslationOrder order, Long expected) {
        if (expected != null && order.getVersion() != expected) throw OfficeError.conflict("Версия заказа устарела.");
    }

    private OrderView save(TranslationOrder order) {
        orders.saveAndFlush(order);
        em.refresh(order);
        return view(order);
    }
    public void archive(UUID id, boolean archived, Long expected) {
        TranslationOrder order = locked(id);
        version(order,expected);
        order.setArchived(archived);
        audit.record(archived ? "ARCHIVE" : "RESTORE","ORDER",id,order.getOrderNumber());
    }
    public void delete(UUID id, Long expected) {
        TranslationOrder order = locked(id);
        version(order,expected);
        if (!order.isArchived()) throw OfficeError.conflict("Сначала отправьте заказ в архив.");
        orders.delete(order);
        audit.record("ORDER_DELETE","ORDER",id,"Удалён заказ " + order.getOrderNumber());
    }

    public void applyAction(UUID id, BulkInput request) {
        TranslationOrder order = locked(id);
        switch (request.action()) {
            case ARCHIVE -> order.setArchived(true);
            case RESTORE -> order.setArchived(false);
            case CHANGE_STATUS -> {
                editable(order);
                if (request.status() == null) throw new IllegalArgumentException("Укажите статус.");
                order.changeStatus(request.status());
            }
            case ADD_TAG, REMOVE_TAG -> {
                editable(order);
                String tag = cleanTag(request.tag());
                if (request.action() == Action.ADD_TAG) order.addTag(tag); else order.removeTag(tag);
            }
        }
        audit.record(request.action().name(),"ORDER",id,"Массовая операция с заказом " + order.getOrderNumber());
    }

    OrderView view(TranslationOrder o) {
        return new OrderView(o.getPublicId(),o.getOrderNumber(),o.getClient().getId(),o.getClient().getName(),
                o.getTitle(),o.getDescription(),o.getSourceLanguage(),o.getTargetLanguage(),o.getWordCount(),
                o.getPrice(),o.getStatus(),o.getDeadline(),o.isUrgent(),new TreeSet<>(o.getTags()),
                o.getDeadlineState(),o.isArchived(),o.getVersion(),o.getCreatedAt(),o.getUpdatedAt());
    }
}
