package dev.frerot.moneylog.dto;

import java.io.Serializable;

import dev.frerot.moneylog.enums.Role;

public record SessionDto(
        String token,
        Long userId,
        String username,
        String fullName,
        Role role) implements Serializable {
}
