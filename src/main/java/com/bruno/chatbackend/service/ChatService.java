package com.bruno.chatbackend.service;

import com.bruno.chatbackend.config.exception.BadRequestException;
import com.bruno.chatbackend.repository.message.MessageEntity;
import com.bruno.chatbackend.repository.message.MessageRepository;
import com.bruno.chatbackend.repository.room.RoomEntity;
import com.bruno.chatbackend.repository.room.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final RoomRepository roomRepository;
    private final MessageRepository messageRepository;
    private final ChatWebSocketHandler webSocketHandler;

    public Flux<RoomEntity> getAllRooms() {
        return roomRepository.findAll();
    }

    public Mono<RoomEntity> createRoom(RoomEntity room) {
        return roomRepository.save(room)
                .onErrorMap(error -> {
                    if (error instanceof org.springframework.dao.DuplicateKeyException) {
                        return new BadRequestException(
                                "Sala com o nome " + room.getName() + " já existe"
                        );
                    }
                    return error;
                });
    }

    public Flux<MessageEntity> getAllMessages(String roomId) {
        return messageRepository.findAllByRoomId(roomId);
    }

    public Mono<MessageEntity> createMessage(MessageEntity message) {
        return messageRepository.save(message)
                .doOnNext(saved -> webSocketHandler.notifyRoom(message.getRoomId(), saved));
    }
}
