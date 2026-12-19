package com.nikhil.pulsechat;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nikhil.pulsechat.dto.MessageDto;
import com.nikhil.pulsechat.dto.SendMessage;
import java.lang.reflect.Type;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** End-to-end tests against a real PostgreSQL: send over STOMP/SockJS, read history over REST. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ChatIntegrationTest {

    @Container @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @LocalServerPort int port;
    @Autowired TestRestTemplate rest;
    @Autowired ObjectMapper objectMapper;

    @Test
    void roomsAreListed() {
        assertThat(rest.getForObject("/api/rooms", String[].class)).contains("general", "tech");
    }

    @Test
    void sentMessageIsBroadcastWithTimestampAndSaved() throws Exception {
        StompSession session = connect();
        CompletableFuture<MessageDto> received = new CompletableFuture<>();
        session.subscribe("/topic/room.tech", new StompFrameHandler() {
            @Override public Type getPayloadType(StompHeaders headers) { return MessageDto.class; }
            @Override public void handleFrame(StompHeaders headers, Object payload) { received.complete((MessageDto) payload); }
        });
        Thread.sleep(300); // let the subscription register before sending

        session.send("/app/chat.send.tech", new SendMessage("nikhil", "hello over websocket"));
        MessageDto broadcast = received.get(5, TimeUnit.SECONDS);

        assertThat(broadcast.id()).isNotNull();
        assertThat(broadcast.createdAt()).isNotNull();
        assertThat(history("tech", 50)).extracting(MessageDto::content).contains("hello over websocket");
        session.disconnect();
    }

    @Test
    void historyReturnsTheNewestMessagesOldestFirst() throws Exception {
        StompSession session = connect();
        for (int i = 1; i <= 5; i++) {
            session.send("/app/chat.send.music", new SendMessage("nikhil", "message " + i));
            Thread.sleep(50);
        }
        Thread.sleep(500);

        assertThat(history("music", 3)).extracting(MessageDto::content)
                .containsExactly("message 3", "message 4", "message 5");
        session.disconnect();
    }

    private List<MessageDto> history(String room, int limit) {
        return rest.exchange("/api/rooms/" + room + "/messages?limit=" + limit, HttpMethod.GET, null,
                new ParameterizedTypeReference<List<MessageDto>>() {}).getBody();
    }

    private StompSession connect() throws Exception {
        var client = new WebSocketStompClient(new SockJsClient(List.of(new WebSocketTransport(new StandardWebSocketClient()))));
        var converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper); // knows OffsetDateTime
        client.setMessageConverter(converter);
        return client.connectAsync("http://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
    }
}
