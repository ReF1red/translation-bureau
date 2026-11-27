package bureau.backend.filter;

import bureau.backend.domain.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import java.util.*;

public record OrderFilter(String q, Long clientId, OrderStatus status, Boolean urgent, DeadlineState deadlineState,
                          String tag, Boolean archived, Comparison wordsOp, Integer words) {
    public enum Comparison { EQ, NE, GT, GTE, LT, LTE }

    public Specification<TranslationOrder> specification() {
        if (words == null && wordsOp != null) throw new IllegalArgumentException("Укажите число слов.");
        return (order, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String term = q.strip().toLowerCase(Locale.ROOT);
                p.add(cb.or(cb.gt(cb.locate(cb.lower(order.get("title")),term),0),
                        cb.gt(cb.locate(cb.lower(order.get("description")),term),0),
                        cb.gt(cb.locate(cb.lower(order.get("orderNumber")),term),0)));
            }
            if (clientId != null) p.add(cb.equal(order.get("client").get("id"),clientId));
            if (status != null) p.add(cb.equal(order.get("status"),status));
            if (urgent != null) p.add(cb.equal(order.get("urgent"),urgent));
            if (archived != null) p.add(cb.equal(order.get("archived"),archived));
            if (tag != null && !tag.isBlank()) p.add(cb.isMember(tag.strip(),order.get("tags")));
            if (deadlineState != null) p.add(cb.equal(order.get("deadlineState"),deadlineState));
            if (words != null) {
                var count = order.<Integer>get("wordCount");
                p.add(switch (wordsOp == null ? Comparison.EQ : wordsOp) {
                    case EQ -> cb.equal(count,words);
                    case NE -> cb.notEqual(count,words);
                    case GT -> cb.gt(count,words);
                    case GTE -> cb.ge(count,words);
                    case LT -> cb.lt(count,words);
                    case LTE -> cb.le(count,words);
                });
            }
            return cb.and(p.toArray(Predicate[]::new));
        };
    }

    public static Sort sorting(String sort, Sort.Direction direction) {
        if (!Set.of("deadline","price","createdAt","orderNumber","wordCount").contains(sort)) {
            throw new IllegalArgumentException("Неизвестное поле сортировки.");
        }
        return Sort.by(direction, sort).and(Sort.by("id"));
    }
}
