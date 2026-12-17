package dev.frerot.moneylog.messaging;

public record NotificationEvent(
        NotificationType type,
        String email,
        String username,
        String fullName,
        String code,
        String expiresAt,
        String subject,
        String message) {

    public static NotificationEvent otp(String email, String username, String fullName, String code,
            String expiresAt) {
        return new NotificationEvent(NotificationType.otp, email, username, fullName, code, expiresAt,
                "Your Money Log login code", null);
    }

    public static NotificationEvent budgetAlert(String email, String username, String fullName, String subject,
            String message) {
        return new NotificationEvent(NotificationType.budget_alert, email, username, fullName, null, null,
                subject, message);
    }
}
