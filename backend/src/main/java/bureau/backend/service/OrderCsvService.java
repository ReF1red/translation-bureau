package bureau.backend.service;

import bureau.backend.domain.*;
import bureau.backend.dto.CsvDtos.*;
import bureau.backend.dto.OfficeDtos.*;
import bureau.backend.error.OfficeError;
import bureau.backend.filter.OrderFilter;
import bureau.backend.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
import org.apache.commons.csv.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.math.BigDecimal;
import java.nio.*;
import java.nio.charset.*;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class OrderCsvService {
    private static final String[] HEADER = {"orderNumber","clientId","title","description","sourceLanguage",
            "targetLanguage","wordCount","price","status","deadline","urgent","tags"};
    private final OrderRepository orders;
    private final OrderService service;
    private final CsvPreviewRepository previews;
    private final Validator validator;
    private final ObjectMapper json;

    private final AuditService audit;

    public OrderCsvService(OrderRepository orders, OrderService service, CsvPreviewRepository previews,
                           Validator validator, ObjectMapper json, AuditService audit) {
        this.audit = audit;
        this.orders = orders;
        this.service = service;
        this.previews = previews;
        this.validator = validator;
        this.json = json;
    }

    @Transactional(readOnly=true)
    public String exportOrders(OrderFilter filter, Sort sort) {
        StringWriter output = new StringWriter();
        try (CSVPrinter csv = new CSVPrinter(output, CSVFormat.DEFAULT)) {
            csv.printRecord((Object[]) HEADER);
            for (TranslationOrder o : orders.findAll(filter.specification(),sort)) {
                csv.printRecord(o.getOrderNumber(),o.getClient().getId(),o.getTitle(),o.getDescription(),
                        o.getSourceLanguage(),o.getTargetLanguage(),o.getWordCount(),o.getPrice(),o.getStatus(),
                        o.getDeadline(),o.isUrgent(),String.join("|",new TreeSet<>(o.getTags())));
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
        return output.toString();
    }

    public Preview preview(MultipartFile file, Mode mode, UUID owner) {
        if (file.isEmpty() || file.getSize() > 1_048_576) throw new IllegalArgumentException("Нужен CSV до 1 МБ.");
        List<PlannedRow> rows = new ArrayList<>();
        List<RowError> errors = new ArrayList<>();
        Set<String> numbers = new HashSet<>();
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build();
        try {
            String content = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(file.getBytes())).toString();
            if (content.startsWith("\uFEFF")) content = content.substring(1);
            try (CSVParser parser = CSVParser.parse(content,format)) {
                if (parser.getHeaderNames().size() != HEADER.length || !parser.getHeaderMap().keySet().equals(Set.of(HEADER)))
                    throw new IllegalArgumentException("Заголовки CSV должны совпадать с экспортом.");
                for (CSVRecord record : parser) {
                    if (rows.size()+errors.size() >= 2000) throw new IllegalArgumentException("Допускается до 2000 строк.");
                    try {
                        if (!record.isConsistent()) throw new IllegalArgumentException("Неверное число столбцов.");
                        OrderInput input = parseRow(record);
                        var violations = validator.validate(input);
                        if (!violations.isEmpty()) throw new IllegalArgumentException("Проверьте поле " +
                                violations.iterator().next().getPropertyPath());
                        if (!numbers.add(input.orderNumber())) throw new IllegalArgumentException("Номер повторяется в файле.");
                        rows.add(service.planImport(input,mode));
                    } catch (NumberFormatException e) {
                        errors.add(new RowError(record.getRecordNumber()+1,"Проверьте ID клиента, число слов и цену."));
                    } catch (DateTimeParseException e) {
                        errors.add(new RowError(record.getRecordNumber()+1,"Срок указывается в формате ГГГГ-ММ-ДД."));
                    } catch (OfficeError | IllegalArgumentException e) {
                        errors.add(new RowError(record.getRecordNumber()+1,e.getMessage()));
                    }
                }
            }
        } catch (IOException | UncheckedIOException e) {
            throw new IllegalArgumentException("Некорректный CSV. Нужны UTF-8 и запятые между столбцами.");
        }
        if (rows.isEmpty() && errors.isEmpty()) throw new IllegalArgumentException("В файле нет заказов.");
        previews.removeExpired(Instant.now());
        UUID ticket = null;
        if (errors.isEmpty()) {
            try {
                ticket = previews.save(new CsvPreview(owner,json.writeValueAsString(rows))).getId();
            } catch (JsonProcessingException e) { throw new IllegalStateException(e); }
        }
        return new Preview(ticket,rows.size(),errors.size(),errors);
    }

    private OrderInput parseRow(CSVRecord r) {
        String number = r.get("orderNumber").strip();
        if (number.isEmpty()) throw new IllegalArgumentException("Укажите номер заказа.");
        String urgent = r.get("urgent").strip();
        if (!urgent.equalsIgnoreCase("true") && !urgent.equalsIgnoreCase("false"))
            throw new IllegalArgumentException("urgent должен быть true или false.");
        String labels = r.get("tags");
        Set<String> tags = labels.isBlank() ? Set.of() : new TreeSet<>(Arrays.asList(labels.split("\\|",-1)));
        return new OrderInput(number,Long.valueOf(r.get("clientId").strip()),r.get("title"),r.get("description"),
                r.get("sourceLanguage"),r.get("targetLanguage"),Integer.valueOf(r.get("wordCount").strip()),
                new BigDecimal(r.get("price").strip()),OrderStatus.valueOf(r.get("status").strip()),
                LocalDate.parse(r.get("deadline").strip()),Boolean.parseBoolean(urgent),tags,null);
    }

    @Transactional
    public Applied apply(UUID ticket, UUID owner) {
        CsvPreview preview = previews.findByIdAndOwnerId(ticket,owner)
                .orElseThrow(() -> OfficeError.missing("Проверка CSV не найдена или уже применена."));
        if (preview.expired()) throw OfficeError.conflict("Повторите проверку CSV.");
        List<PlannedRow> rows;
        try {
            rows = json.readValue(preview.getRowsJson(),new TypeReference<List<PlannedRow>>(){});
        } catch (JsonProcessingException e) { throw new IllegalStateException(e); }
        int created=0, updated=0, unchanged=0;
        for (PlannedRow row : rows) {
            if (row.existingId() == null) {
                service.create(row.input());
                created++;
            } else {
                TranslationOrder existing = service.locked(row.existingId());
                if (existing.getVersion() != row.expectedVersion())
                    throw OfficeError.conflict("Заказ изменился после проверки CSV.");
                if (row.unchanged()) {
                    unchanged++;
                } else {
                    service.update(row.existingId(),row.input());
                    updated++;
                }
            }
        }
        previews.delete(preview);
        audit.record("CSV_APPLY","IMPORT",ticket,"Создано: " + created + ", обновлено: " + updated);
        return new Applied(created,updated,unchanged);
    }
}
