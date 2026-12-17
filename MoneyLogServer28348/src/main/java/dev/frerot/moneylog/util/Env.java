package dev.frerot.moneylog.util;

import io.github.cdimascio.dotenv.Dotenv;

public final class Env {

    private static final Dotenv DOTENV = Dotenv.configure()
            .ignoreIfMissing()
            .load();

    private Env() {
    }

    public static String get(String key) {
        String value = DOTENV.get(key);
        return value == null || value.isBlank() ? null : value;
    }

    public static String get(String key, String defaultValue) {
        String value = get(key);
        return value == null ? defaultValue : value;
    }

    public static String require(String key) {
        String value = get(key);
        if (value == null) {
            throw new IllegalStateException("Missing environment variable " + key + " (set it in .env)");
        }
        return value;
    }

    public static int getInt(String key, int defaultValue) {
        String value = get(key);
        return value == null ? defaultValue : Integer.parseInt(value.trim());
    }
}
