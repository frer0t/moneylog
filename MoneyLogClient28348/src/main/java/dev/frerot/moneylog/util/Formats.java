package dev.frerot.moneylog.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class Formats {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private Formats() {
    }

    public static String money(BigDecimal value) {
        return Session.currency() + " " + number(value);
    }

    public static String signedMoney(BigDecimal value, boolean income) {
        return (income ? "+ " : "- ") + money(value);
    }

    public static String number(BigDecimal value) {
        return new DecimalFormat("#,##0.00").format(value == null ? BigDecimal.ZERO : value);
    }

    public static String compact(double value) {
        double abs = Math.abs(value);
        if (abs >= 1_000_000_000) {
            return trim(value / 1_000_000_000) + "B";
        }
        if (abs >= 1_000_000) {
            return trim(value / 1_000_000) + "M";
        }
        if (abs >= 1_000) {
            return trim(value / 1_000) + "K";
        }
        return trim(value);
    }

    private static String trim(double value) {
        return new DecimalFormat("#,##0.#").format(value);
    }

    public static String date(LocalDate date) {
        return date == null ? "" : DATE.format(date);
    }

    public static String label(Enum<?> value) {
        if (value == null) {
            return "";
        }
        String text = value.name().replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
