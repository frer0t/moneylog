package dev.frerot.moneylog.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import dev.frerot.moneylog.enums.Role;

public record UserDto(
        Long id,
        String username,
        String email,
        Role role,
        boolean active,
        LocalDateTime createdAt,
        String fullName,
        String phone,
        String currency,
        BigDecimal monthlyIncome) implements Serializable {
}
