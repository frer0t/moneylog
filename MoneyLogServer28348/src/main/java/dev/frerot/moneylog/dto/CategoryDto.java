package dev.frerot.moneylog.dto;

import java.io.Serializable;

import dev.frerot.moneylog.enums.CategoryType;

public record CategoryDto(
        Long id,
        String name,
        CategoryType type,
        String icon) implements Serializable {
}
