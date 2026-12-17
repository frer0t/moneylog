package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import dev.frerot.moneylog.enums.Role;

public record UserActivityDto(
        Long id,
        String username,
        String fullName,
        String email,
        Role role,
        boolean active,
        LocalDateTime joined,
        long accounts,
        long transactions,
        BigDecimal income,
        BigDecimal expenses) implements Serializable {
}
