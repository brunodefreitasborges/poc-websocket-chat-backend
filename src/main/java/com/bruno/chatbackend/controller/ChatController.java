package com.bruno.chatbackend.controller;

import com.bruno.chatbackend.controller.request.MessageRequest;
import com.bruno.chatbackend.controller.request.RoomRequest;
import com.bruno.chatbackend.repository.message.MessageEntity;
import com.bruno.chatbackend.repository.message.MessageRepository;
import com.bruno.chatbackend.repository.room.RoomEntity;
import com.bruno.chatbackend.repository.room.RoomRepository;
import com.bruno.chatbackend.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @GetMapping("room")
    public Flux<RoomEntity> getAllRooms() {
        return chatService.getAllRooms();
    }

    @PostMapping("room")
    public Mono<RoomEntity> createRoom(@RequestBody RoomRequest roomRequest) {
        return chatService.createRoom(roomRequest.toEntity());
    }

    @GetMapping("message/{roomId}")
    public Flux<MessageEntity> getAllMessages(@PathVariable String roomId) {
        return chatService.getAllMessages(roomId);
    }

    @PostMapping("message")
    public Mono<MessageEntity> createMessage(@RequestBody MessageRequest messageRequest) {
        return chatService.createMessage(messageRequest.toEntity());
    }


}
