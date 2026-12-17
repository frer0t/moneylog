package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;

import dev.frerot.moneylog.enums.AccountType;

public record AccountDto(
        Long id,
        String name,
        AccountType type,
        BigDecimal balance) implements Serializable {
}
