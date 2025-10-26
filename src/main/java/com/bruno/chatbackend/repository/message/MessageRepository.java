package com.bruno.chatbackend.repository.message;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;

@Repository
public interface MessageRepository extends ReactiveMongoRepository<MessageEntity, String> {
    Flux<MessageEntity> findAllByRoomId(String roomId);
}
