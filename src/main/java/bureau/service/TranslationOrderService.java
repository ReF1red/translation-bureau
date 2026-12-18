package bureau.service;

import bureau.exception.BusinessException;
import bureau.exception.EntityNotFoundException;
import bureau.model.OrderStatus;
import bureau.model.TranslationOrder;
import bureau.repository.TranslationOrderRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class TranslationOrderService {
    private static final String STALE_ORDER = "Заказ уже изменён. Обновите список и повторите действие.";
    private final TranslationOrderRepository orderRepository;
    private final ClientService clientService;

    public TranslationOrderService(TranslationOrderRepository orderRepository, ClientService clientService) {
        this.orderRepository = orderRepository;
        this.clientService = clientService;
    }

    public TranslationOrder create(TranslationOrder order) {
        if (order == null) {
            throw new BusinessException("Данные заказа не указаны.");
        }
        if (order.getStatus() != OrderStatus.NEW) {
            throw new BusinessException("Новый заказ должен иметь статус «Новый».");
        }
        order.setId(0);
        order.setCreatedAt(LocalDateTime.now());
        validate(order, null);
        return orderRepository.create(order);
    }

    public List<TranslationOrder> getAll() {
        return orderRepository.findAll();
    }

    public List<TranslationOrder> searchByTitle(String text) {
        String query = prepareSearchText(text);
        return orderRepository.findAll().stream()
                .filter(order -> order.getTitle().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    public List<TranslationOrder> searchByNumber(String text) {
        String query = prepareSearchText(text);
        return orderRepository.findAll().stream()
                .filter(order -> order.getOrderNumber().equalsIgnoreCase(query))
                .toList();
    }

    public List<TranslationOrder> searchByDescription(String text) {
        String query = prepareSearchText(text);
        return orderRepository.findAll().stream()
                .filter(order -> order.getDescription() != null
                        && order.getDescription().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    public List<TranslationOrder> filter(OrderStatus status, Long clientId) {
        if (clientId != null) {
            clientService.getById(clientId);
        }
        return orderRepository.findAll().stream()
                .filter(order -> status == null || order.getStatus() == status)
                .filter(order -> clientId == null || order.getClientId() == clientId)
                .toList();
    }

    public List<TranslationOrder> searchAndFilter(List<TranslationOrder> orders, String text,
                                                 OrderStatus status, Long clientId) {
        String query = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        return orders.stream()
                .filter(order -> query.isEmpty() || order.getOrderNumber().toLowerCase(Locale.ROOT).contains(query)
                        || order.getTitle().toLowerCase(Locale.ROOT).contains(query)
                        || (order.getDescription() != null
                        && order.getDescription().toLowerCase(Locale.ROOT).contains(query)))
                .filter(order -> status == null || order.getStatus() == status)
                .filter(order -> clientId == null || order.getClientId() == clientId)
                .toList();
    }

    public List<TranslationOrder> sortByDeadline(List<TranslationOrder> orders, boolean ascending) {
        Comparator<TranslationOrder> comparator = Comparator.comparing(TranslationOrder::getDeadline);
        if (!ascending) {
            comparator = comparator.reversed();
        }
        return orders.stream()
                .sorted(comparator.thenComparingLong(TranslationOrder::getId))
                .toList();
    }

    public List<TranslationOrder> sortByPrice(List<TranslationOrder> orders, boolean ascending) {
        Comparator<TranslationOrder> comparator = Comparator.comparing(TranslationOrder::getPrice);
        if (!ascending) {
            comparator = comparator.reversed();
        }
        return orders.stream()
                .sorted(comparator.thenComparingLong(TranslationOrder::getId))
                .toList();
    }

    private String prepareSearchText(String text) {
        if (text == null || text.isBlank()) {
            throw new BusinessException("Введите текст для поиска.");
        }
        return text.trim().toLowerCase(Locale.ROOT);
    }

    public TranslationOrder getById(long id) {
        if (id <= 0) {
            throw new BusinessException("ID заказа должен быть положительным.");
        }
        TranslationOrder order = orderRepository.findById(id);
        if (order == null) {
            throw new EntityNotFoundException("Заказ с ID " + id + " не найден.");
        }
        return order;
    }

    public void update(TranslationOrder order) {
        if (order == null) {
            throw new BusinessException("Данные заказа не указаны.");
        }
        TranslationOrder previous = getById(order.getId());
        if (order.getVersion() != previous.getVersion()) {
            throw new BusinessException(STALE_ORDER);
        }
        if (previous.getStatus() == OrderStatus.COMPLETED || previous.getStatus() == OrderStatus.CANCELLED) {
            throw new BusinessException("Завершённый или отменённый заказ нельзя изменять.");
        }

        order.setOrderNumber(previous.getOrderNumber());
        order.setCreatedAt(previous.getCreatedAt());
        validate(order, previous);
        if (!order.getDeadline().equals(previous.getDeadline()) && order.getDeadline().isBefore(LocalDate.now())) {
            throw new BusinessException("Новый срок не может быть раньше сегодняшнего дня.");
        }
        validateTransition(previous.getStatus(), order.getStatus());
        if (!orderRepository.update(order)) {
            throw new BusinessException(STALE_ORDER);
        }
    }

    public TranslationOrder changeStatus(TranslationOrder selected, OrderStatus status) {
        TranslationOrder order = getById(selected.getId());
        if (order.getVersion() != selected.getVersion()) {
            throw new BusinessException(STALE_ORDER);
        }
        order.setStatus(status);
        update(order);
        return order;
    }

    public List<OrderStatus> getAllowedNextStatuses(OrderStatus status) {
        if (status == null) {
            throw new BusinessException("Статус заказа не указан.");
        }
        return switch (status) {
            case NEW -> List.of(OrderStatus.IN_PROGRESS, OrderStatus.CANCELLED);
            case IN_PROGRESS -> List.of(OrderStatus.COMPLETED, OrderStatus.CANCELLED);
            case COMPLETED, CANCELLED -> List.of();
        };
    }

    public void archive(TranslationOrder order) {
        if (!orderRepository.archive(order.getId(), order.getVersion())) {
            throw new BusinessException(STALE_ORDER);
        }
    }

    private void validate(TranslationOrder order, TranslationOrder previous) {
        order.setTitle(requiredText(order.getTitle(), "Название", 200));
        order.setSourceLanguage(requiredText(order.getSourceLanguage(), "Исходный язык", 50));
        order.setTargetLanguage(requiredText(order.getTargetLanguage(), "Язык перевода", 50));
        if (order.getSourceLanguage().equalsIgnoreCase(order.getTargetLanguage())) {
            throw new BusinessException("Исходный язык и язык перевода должны различаться.");
        }
        if (order.getDescription() != null) {
            order.setDescription(order.getDescription().trim());
        }
        if (order.getWordCount() <= 0) {
            throw new BusinessException("Количество слов должно быть больше нуля.");
        }

        BigDecimal price = order.getPrice();
        if (price == null || price.signum() < 0 || price.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new BusinessException("Стоимость должна быть от 0 до 9999999999.99 руб.");
        }
        if (price.stripTrailingZeros().scale() > 2) {
            throw new BusinessException("В стоимости допускается не больше двух знаков после запятой.");
        }
        order.setPrice(price.setScale(2));

        if (order.getDeadline() == null || order.getDeadline().isBefore(order.getCreatedAt().toLocalDate())) {
            throw new BusinessException("Срок обязателен и не может быть раньше даты создания заказа.");
        }
        if (order.getStatus() == null) {
            throw new BusinessException("Статус заказа не указан.");
        }
        if (!clientService.getById(order.getClientId()).isActive()
                && (previous == null || previous.getClientId() != order.getClientId())) {
            throw new BusinessException("Нельзя назначить заказ отключённому клиенту.");
        }
    }

    private void validateTransition(OrderStatus from, OrderStatus to) {
        if (from == to) {
            return;
        }
        if (getAllowedNextStatuses(from).contains(to)) {
            return;
        }
        throw new BusinessException("Нельзя изменить статус «" + from.getTitle() + "» на «" + to.getTitle() + "».");
    }

    private String requiredText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(field + ": поле не должно быть пустым.");
        }
        String text = value.trim();
        if (text.length() > maxLength) {
            throw new BusinessException(field + ": максимум " + maxLength + " символов.");
        }
        return text;
    }
}
