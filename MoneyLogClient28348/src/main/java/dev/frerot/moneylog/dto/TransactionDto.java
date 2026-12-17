package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import dev.frerot.moneylog.enums.TransactionType;

public record TransactionDto(
        Long id,
        BigDecimal amount,
        TransactionType type,
        LocalDate date,
        String description,
        Long accountId,
        String accountName,
        Long categoryId,
        String categoryName,
        List<String> tags) implements Serializable {
}
