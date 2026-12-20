package dev.frerot.moneylog.dto;

import java.io.Serializable;

public record ChatReplyDto(
        String text,
        TransactionDraftDto proposal,
        String accountName,
        String categoryName) implements Serializable {
}
