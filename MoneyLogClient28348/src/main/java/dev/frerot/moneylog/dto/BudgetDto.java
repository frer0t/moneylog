package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;

import dev.frerot.moneylog.enums.BudgetStatus;

public record BudgetDto(
        Long id,
        Long categoryId,
        String categoryName,
        int month,
        int year,
        BigDecimal limitAmount,
        BigDecimal spent,
        BigDecimal remaining,
        BudgetStatus status) implements Serializable {
}
