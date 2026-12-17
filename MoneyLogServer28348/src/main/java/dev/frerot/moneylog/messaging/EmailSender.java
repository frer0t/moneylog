package dev.frerot.moneylog.messaging;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;

public class EmailSender {

    private final Resend resend;
    private final String from;

    public EmailSender(String apiKey, String from) {
        this.resend = new Resend(apiKey);
        this.from = from;
    }

    public String send(String to, String subject, String html, String text) throws ResendException {
        CreateEmailOptions options = CreateEmailOptions.builder()
                .from(from)
                .to(to)
                .subject(subject)
                .html(html)
                .text(text)
                .build();
        return resend.emails().send(options).getId();
    }
}
