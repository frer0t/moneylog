package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import dev.frerot.moneylog.enums.TransactionType;

/**
 * A transaction suggested by AI quick add. It is never saved by the server: the client fills the form with it
 * and the user reviews it before clicking Add. Any field the AI could not work out is null.
 */
public record TransactionDraftDto(
        TransactionType type,
        BigDecimal amount,
        LocalDate date,
        Long accountId,
        Long categoryId,
        String description,
        List<String> tags) implements Serializable {
}
