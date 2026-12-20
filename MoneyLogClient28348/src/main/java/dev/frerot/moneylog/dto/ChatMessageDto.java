package dev.frerot.moneylog.dto;

import java.io.Serializable;

/** One turn of the assistant conversation. role is "user" or "assistant". */
public record ChatMessageDto(String role, String text) implements Serializable {

    public static ChatMessageDto user(String text) {
        return new ChatMessageDto("user", text);
    }

    public static ChatMessageDto assistant(String text) {
        return new ChatMessageDto("assistant", text);
    }
}
