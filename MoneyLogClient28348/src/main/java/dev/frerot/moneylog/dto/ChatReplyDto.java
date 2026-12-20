package dev.frerot.moneylog.dto;

import java.io.Serializable;

/**
 * The assistant's answer. When the user asked to record something, proposal holds a complete, validated
 * transaction that the client shows as a card to confirm; nothing is saved until the user clicks Add.
 */
public record ChatReplyDto(
        String text,
        TransactionDraftDto proposal,
        String accountName,
        String categoryName) implements Serializable {
}
