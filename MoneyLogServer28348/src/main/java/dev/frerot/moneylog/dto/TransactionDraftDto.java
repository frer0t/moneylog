package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import dev.frerot.moneylog.enums.TransactionType;

public record TransactionDraftDto(
        TransactionType type,
        BigDecimal amount,
        LocalDate date,
        Long accountId,
        Long categoryId,
        String description,
        List<String> tags) implements Serializable {
}
