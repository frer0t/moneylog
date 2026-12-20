package dev.frerot.moneylog.util;

import dev.frerot.moneylog.dto.SessionDto;
import dev.frerot.moneylog.enums.Role;

public final class Session {

    private static SessionDto current;
    private static String currency = "RWF";

    private Session() {
    }

    public static void start(SessionDto session) {
        current = session;
    }

    public static void clear() {
        current = null;
        currency = "RWF";
        AssistantHistory.clear();
    }

    public static boolean isActive() {
        return current != null;
    }

    public static String token() {
        return current == null ? null : current.token();
    }

    public static Long userId() {
        return current == null ? null : current.userId();
    }

    public static String username() {
        return current == null ? "" : current.username();
    }

    public static String displayName() {
        if (current == null) {
            return "";
        }
        String name = current.fullName();
        return name == null || name.isBlank() ? current.username() : name;
    }

    public static boolean isAdmin() {
        return current != null && current.role() == Role.admin;
    }

    public static String currency() {
        return currency;
    }

    public static void setCurrency(String value) {
        if (value != null && !value.isBlank()) {
            currency = value;
        }
    }

    public static void setFullName(String fullName) {
        if (current != null) {
            current = new SessionDto(current.token(), current.userId(), current.username(), fullName, current.role());
        }
    }
}
