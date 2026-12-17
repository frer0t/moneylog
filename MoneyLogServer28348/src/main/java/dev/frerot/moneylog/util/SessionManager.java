package dev.frerot.moneylog.util;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import dev.frerot.moneylog.enums.Role;
import dev.frerot.moneylog.exception.UnauthorizedAccessException;
import dev.frerot.moneylog.model.User;

public final class SessionManager {

    public record UserSession(Long userId, String username, Role role) {
    }

    private static final class Entry {
        private final UserSession session;
        private volatile Instant lastSeen = Instant.now();

        private Entry(UserSession session) {
            this.session = session;
        }
    }

    private static final Duration IDLE_TIMEOUT = Duration.ofHours(2);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, Entry> SESSIONS = new ConcurrentHashMap<>();

    private SessionManager() {
    }

    public static String create(User user) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        SESSIONS.put(token, new Entry(new UserSession(user.getId(), user.getUsername(), user.getRole())));
        return token;
    }

    public static UserSession require(String token) throws UnauthorizedAccessException {
        Entry entry = token == null ? null : SESSIONS.get(token);
        if (entry == null) {
            throw new UnauthorizedAccessException("You are not logged in. Please log in again.");
        }
        if (entry.lastSeen.plus(IDLE_TIMEOUT).isBefore(Instant.now())) {
            SESSIONS.remove(token);
            throw new UnauthorizedAccessException("Your session expired. Please log in again.");
        }
        entry.lastSeen = Instant.now();
        return entry.session;
    }

    public static UserSession requireAdmin(String token) throws UnauthorizedAccessException {
        UserSession session = require(token);
        if (session.role() != Role.admin) {
            throw new UnauthorizedAccessException("Only an administrator can do this.");
        }
        return session;
    }

    public static void remove(String token) {
        if (token != null) {
            SESSIONS.remove(token);
        }
    }

    public static void removeUser(Long userId) {
        SESSIONS.values().removeIf(entry -> entry.session.userId().equals(userId));
    }
}
