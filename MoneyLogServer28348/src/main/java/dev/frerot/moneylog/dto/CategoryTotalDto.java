package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;

import dev.frerot.moneylog.enums.CategoryType;

public record CategoryTotalDto(
        Long categoryId,
        String category,
        String icon,
        CategoryType type,
        BigDecimal total,
        long transactions) implements Serializable {
}
