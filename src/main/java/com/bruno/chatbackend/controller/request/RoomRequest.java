package com.bruno.chatbackend.controller.request;

import com.bruno.chatbackend.repository.room.RoomEntity;
import jakarta.validation.constraints.NotBlank;

public record RoomRequest(
        @NotBlank
        String name
) {

        public RoomEntity toEntity() {
                return RoomEntity.builder()
                        .name(name)
                        .build();
        }
}
