package com.bruno.chatbackend.config.exception;

import lombok.Builder;

@Builder
public record ExceptionModel(
        Integer code,
        String message
) {
}
