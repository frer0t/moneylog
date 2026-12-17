package dev.frerot.moneylog.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

import dev.frerot.moneylog.exception.ValidationException;

public final class UiValidator {

    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_.]{3,50}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^07\\d{8}$");
    private static final Pattern PASSWORD = Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,100}$");
    private static final Pattern OTP = Pattern.compile("^\\d{6}$");
    private static final Pattern CURRENCY = Pattern.compile("^[A-Za-z]{3}$");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999999.99");

    private UiValidator() {
    }

    public static String required(String value, String field) throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required");
        }
        return value.trim();
    }

    public static <T> T required(T value, String field) throws ValidationException {
        if (value == null) {
            throw new ValidationException(field + " is required");
        }
        return value;
    }

    public static String optional(String value, int max, String field) throws ValidationException {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters");
        }
        return trimmed;
    }

    public static String text(String value, int max, String field) throws ValidationException {
        String trimmed = required(value, field);
        if (trimmed.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters");
        }
        return trimmed;
    }

    public static String username(String value) throws ValidationException {
        String username = required(value, "Username");
        if (!USERNAME.matcher(username).matches()) {
            throw new ValidationException("Username must be 3-50 characters: letters, digits, '_' or '.'");
        }
        return username;
    }

    public static String email(String value) throws ValidationException {
        String email = required(value, "Email");
        if (email.length() > 100 || !EMAIL.matcher(email).matches()) {
            throw new ValidationException("Email address is not valid");
        }
        return email.toLowerCase();
    }

    public static String password(char[] value) throws ValidationException {
        String password = value == null ? "" : new String(value);
        if (!PASSWORD.matcher(password).matches()) {
            throw new ValidationException(
                    "Password must be at least 8 characters with an uppercase letter, a lowercase letter, a digit and a symbol");
        }
        return password;
    }

    public static void passwordsMatch(char[] password, char[] confirm) throws ValidationException {
        if (!new String(password).equals(new String(confirm))) {
            throw new ValidationException("Passwords do not match");
        }
    }

    public static String phone(String value) throws ValidationException {
        if (value == null || value.isBlank()) {
            return null;
        }
        String phone = value.replaceAll("\\s", "");
        if (!PHONE.matcher(phone).matches()) {
            throw new ValidationException("Phone must look like 07XXXXXXXX");
        }
        return phone;
    }

    public static String otp(String value) throws ValidationException {
        String code = required(value, "Code");
        if (!OTP.matcher(code).matches()) {
            throw new ValidationException("The code must be exactly 6 digits");
        }
        return code;
    }

    public static String currency(String value) throws ValidationException {
        String currency = required(value, "Currency");
        if (!CURRENCY.matcher(currency).matches()) {
            throw new ValidationException("Currency must be a 3-letter code like RWF");
        }
        return currency.toUpperCase();
    }

    public static BigDecimal amount(String value, String field) throws ValidationException {
        BigDecimal amount = decimal(required(value, field), field);
        if (amount.signum() <= 0) {
            throw new ValidationException(field + " must be greater than zero");
        }
        return amount;
    }

    public static BigDecimal optionalAmount(String value, String field) throws ValidationException {
        if (value == null || value.isBlank()) {
            return null;
        }
        BigDecimal amount = decimal(value.trim(), field);
        if (amount.signum() < 0) {
            throw new ValidationException(field + " cannot be negative");
        }
        return amount;
    }

    private static BigDecimal decimal(String value, String field) throws ValidationException {
        BigDecimal amount;
        try {
            amount = new BigDecimal(value.replace(",", ""));
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " must be a number");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ValidationException(field + " can have at most 2 decimal places");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new ValidationException(field + " is too large");
        }
        return amount.setScale(2);
    }

    public static LocalDate date(String value, String field) throws ValidationException {
        try {
            return LocalDate.parse(required(value, field));
        } catch (DateTimeParseException e) {
            throw new ValidationException(field + " must be a date like 2026-12-31");
        }
    }

    public static LocalDate optionalDate(String value, String field) throws ValidationException {
        return value == null || value.isBlank() ? null : date(value, field);
    }

    public static LocalDate notFuture(LocalDate date, String field) throws ValidationException {
        if (required(date, field).isAfter(LocalDate.now())) {
            throw new ValidationException(field + " cannot be in the future");
        }
        return date;
    }

    public static void dateRange(LocalDate from, LocalDate to) throws ValidationException {
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("The start date must be before the end date");
        }
    }
}
