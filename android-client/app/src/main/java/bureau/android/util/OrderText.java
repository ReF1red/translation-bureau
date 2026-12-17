package bureau.android.util;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

public final class OrderText {
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private OrderText() {}

    public static String date(String iso) {
        return LocalDate.parse(iso).format(DATE);
    }

    public static String time(String iso) {
        return LocalDateTime.parse(iso).format(DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm"));
    }

    public static String localTime(String instant) {
        return Instant.parse(instant).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm"));
    }

    public static String price(BigDecimal value) {
        return value.setScale(2).toPlainString().replace('.', ',') + " ₽";
    }

    public static List<String> tags(String text) {
        List<String> labels = new ArrayList<>();
        for (String part : text.split("\\|")) {
            String tag = part.trim();
            if (tag.length() > 64) throw new IllegalArgumentException("Тег длиннее 64 символов.");
            if (!tag.isEmpty() && !labels.contains(tag)) labels.add(tag);
        }
        return labels;
    }
}
