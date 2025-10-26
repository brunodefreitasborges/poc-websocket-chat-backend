package com.bruno.chatbackend.service;

import com.bruno.chatbackend.repository.message.MessageEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.socket.WebSocketHandler;
import org.springframework.web.reactive.socket.WebSocketSession;
import org.springframework.web.reactive.socket.WebSocketMessage;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handler de WebSocket para gerenciamento de salas de chat e envio de mensagens.
 *
 * Este handler é responsável por:
 * - Aceitar novas conexões WebSocket para salas de chat específicas.
 * - Manter um mapa de salas ativas e seus respectivos sinks reativos.
 * - Enviar mensagens para todos os clientes conectados em uma determinada sala.
 * - Registrar eventos de WebSocket, como conexão, desconexão, mensagem recebida e mensagem enviada.
 *
 * Utiliza Project Reactor e suporte reativo de WebSocket do Spring WebFlux para comunicação
 * não-bloqueante e com backpressure entre o servidor e múltiplos clientes.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ChatWebSocketHandler implements WebSocketHandler {

    /**
     * ObjectMapper do Jackson para serializar e desserializar objetos MessageEntity.
     */
    private final ObjectMapper mapper;

    /**
     * Mapa de IDs de salas de chat para seus sinks reativos de mensagens.
     * Cada sink permite enviar mensagens para todos os clientes conectados a uma sala específica.
     * Usa ConcurrentHashMap para acesso thread-safe.
     */
    private final Map<String, Sinks.Many<MessageEntity>> rooms = new ConcurrentHashMap<>();

    /**
     * Trata uma nova sessão WebSocket.
     *
     * Ao conectar um cliente:
     * - Determina o ID da sala a partir da URL do WebSocket.
     * - Cria um novo sink reativo se não existir um para a sala.
     * - Configura um Flux de mensagens de saída para enviar ao cliente.
     * - Recebe mensagens do cliente (atualmente apenas registradas em log).
     * - Registra logs de conexão, desconexão e mensagens.
     *
     * @param session a sessão WebSocket do cliente conectado
     * @return um Mono que completa quando a sessão WebSocket é encerrada
     */
    @Override
    public Mono<Void> handle(WebSocketSession session) {
        String path = session.getHandshakeInfo().getUri().getPath();
        String roomId = path.substring(path.lastIndexOf('/') + 1);

        log.info("Novo cliente WebSocket conectado na sala '{}', sessionId={}", roomId, session.getId());

        // Obtém ou cria um sink para a sala
        Sinks.Many<MessageEntity> sink = rooms.computeIfAbsent(roomId, id -> {
            log.info("Criando novo sink para a sala '{}'", id);
            return Sinks.many().multicast().onBackpressureBuffer();
        });

        // Recebe mensagens do cliente (apenas logadas)
        Mono<Void> inbound = session.receive()
                .doOnNext(msg -> log.debug("Mensagem recebida do cliente: {}", msg.getPayloadAsText()))
                .then();

        // Flux de mensagens de saída para o cliente
        Flux<WebSocketMessage> outbound = sink.asFlux()
                .doOnNext(msg -> log.info("Enviando mensagem para a sala '{}': {}", roomId, msg))
                .map(this::toJson)
                .map(session::textMessage);

        // Combina fluxos de entrada e saída e registra desconexão
        return session.send(outbound)
                .and(inbound)
                .doFinally(sig -> log.info("Cliente desconectado da sala '{}', sessionId={}, sinal={}", roomId, session.getId(), sig));
    }

    /**
     * Serializa uma MessageEntity em uma string JSON.
     *
     * @param message a mensagem a ser serializada
     * @return a representação JSON da mensagem
     * @throws RuntimeException se a serialização falhar
     */
    private String toJson(MessageEntity message) {
        try {
            return mapper.writeValueAsString(message);
        } catch (Exception e) {
            throw new RuntimeException("Falha ao serializar a mensagem: " + message, e);
        }
    }

    /**
     * Envia uma mensagem para todos os clientes conectados a uma sala específica.
     *
     * Se a sala não tiver um sink ativo (nenhum cliente conectado), um aviso é registrado
     * e a mensagem não é enviada.
     *
     * @param roomId  o ID da sala a ser notificada
     * @param message a mensagem a ser enviada
     */
    public void notifyRoom(String roomId, MessageEntity message) {
        Sinks.Many<MessageEntity> sink = rooms.get(roomId);
        if (sink != null) {
            log.info("Notificando sala '{}': {}", roomId, message);
            sink.tryEmitNext(message);
        } else {
            log.warn("Nenhum sink ativo encontrado para a sala '{}'. Mensagem não enviada: {}", roomId, message);
        }
    }
}
