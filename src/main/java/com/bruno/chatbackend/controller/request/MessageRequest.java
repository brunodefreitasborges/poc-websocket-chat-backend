package com.bruno.chatbackend.controller.request;

import com.bruno.chatbackend.repository.message.MessageEntity;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public record MessageRequest(
        @NotBlank
         String roomId,
        @NotBlank
         String username,
        @NotBlank
         String message
) {
    public MessageEntity toEntity() {
        return MessageEntity.builder()
                .roomId(roomId)
                .timestamp(Instant.now())
                .username(username)
                .message(message)
                .build();
    }
}
