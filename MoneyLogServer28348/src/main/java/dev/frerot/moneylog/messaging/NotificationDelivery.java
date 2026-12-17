package dev.frerot.moneylog.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NotificationDelivery {

    private static final Logger log = LoggerFactory.getLogger(NotificationDelivery.class);
    private static final Logger OTP_LOG = LoggerFactory.getLogger("OTP");

    private static volatile EmailSender sender;

    private NotificationDelivery() {
    }

    public static void init(EmailSender emailSender) {
        sender = emailSender;
    }

    public static boolean emailEnabled() {
        return sender != null;
    }

    public static void deliver(NotificationEvent event) {
        if (sender == null) {
            fallback(event, "email not configured");
            return;
        }
        try {
            String id = sender.send(event.email(), event.subject(), html(event), text(event));
            if (event.type() == NotificationType.otp) {
                OTP_LOG.info("user={} email={} delivery=email id={}", event.username(), event.email(), id);
            } else {
                log.info("Budget alert emailed to {} (id {})", event.email(), id);
            }
        } catch (Exception e) {
            fallback(event, e.getMessage());
        }
    }

    private static void fallback(NotificationEvent event, String reason) {
        if (event.type() == NotificationType.otp) {
            OTP_LOG.info("user={} email={} code={} expires={} delivery=log-only reason={}",
                    event.username(), event.email(), event.code(), event.expiresAt(), reason);
        } else {
            log.warn("Budget alert for {} not emailed ({}): {}", event.email(), reason, event.message());
        }
    }

    private static String text(NotificationEvent event) {
        String name = event.fullName() == null ? event.username() : event.fullName();
        if (event.type() == NotificationType.otp) {
            return "Hello " + name + ",\n\nYour Money Log login code is " + event.code()
                    + ".\nIt expires in 5 minutes and can be used once.\n\n"
                    + "If you didn't try to log in, change your password.";
        }
        return "Hello " + name + ",\n\n" + event.message() + "\n\nMoney Log";
    }

    private static String html(NotificationEvent event) {
        String name = escape(event.fullName() == null ? event.username() : event.fullName());
        String body;
        if (event.type() == NotificationType.otp) {
            body = "<p>Hello " + name + ",</p>"
                    + "<p>Your Money Log login code is:</p>"
                    + "<p style=\"font-size:32px;font-weight:bold;letter-spacing:6px;margin:16px 0\">"
                    + escape(event.code()) + "</p>"
                    + "<p>It expires in 5 minutes and can be used once.</p>"
                    + "<p style=\"color:#666\">If you didn't try to log in, change your password.</p>";
        } else {
            body = "<p>Hello " + name + ",</p><p>" + escape(event.message()) + "</p>";
        }
        return "<div style=\"font-family:Arial,sans-serif;font-size:15px;color:#222\">"
                + "<h2 style=\"color:#1f7a4d\">Money Log</h2>" + body + "</div>";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
