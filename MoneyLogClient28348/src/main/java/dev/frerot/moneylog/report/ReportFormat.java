package dev.frerot.moneylog.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import dev.frerot.moneylog.util.Formats;

public final class ReportFormat {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.ENGLISH);

    private ReportFormat() {
    }

    public static String display(Object value, Report.Kind kind) {
        if (value == null) {
            return "";
        }
        return switch (kind) {
            case MONEY -> Formats.money((BigDecimal) value);
            case SIGNED_MONEY -> {
                BigDecimal amount = (BigDecimal) value;
                yield (amount.signum() < 0 ? "- " : "+ ") + Formats.money(amount.abs());
            }
            case NUMBER -> String.format(Locale.ENGLISH, "%,d", ((Number) value).longValue());
            case PERCENT -> String.format(Locale.ENGLISH, "%.1f%%", ((Number) value).doubleValue());
            case DATE -> date(value);
            case TEXT -> value instanceof YearMonth month ? month.format(MONTH) : String.valueOf(value);
        };
    }

    public static String raw(Object value, Report.Kind kind) {
        if (value == null) {
            return "";
        }
        if (value instanceof BigDecimal decimal) {
            return decimal.setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        if (kind == Report.Kind.PERCENT) {
            return String.format(Locale.ENGLISH, "%.1f", ((Number) value).doubleValue());
        }
        if (value instanceof LocalDate || value instanceof LocalDateTime) {
            return value instanceof LocalDateTime time ? time.toLocalDate().toString() : value.toString();
        }
        return display(value, kind);
    }

    public static String stamp() {
        return LocalDateTime.now().format(STAMP);
    }

    private static String date(Object value) {
        if (value instanceof LocalDateTime time) {
            return Formats.date(time.toLocalDate());
        }
        return value instanceof LocalDate date ? Formats.date(date) : String.valueOf(value);
    }
}
