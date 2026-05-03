package com.nikhil.pulsechat.controller;

import com.nikhil.pulsechat.dto.MessageDto;
import com.nikhil.pulsechat.dto.SendMessage;
import com.nikhil.pulsechat.dto.TypingDto;
import com.nikhil.pulsechat.model.Message;
import com.nikhil.pulsechat.repo.MessageRepository;
import jakarta.validation.Valid;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

@Controller
public class ChatController {

    private final MessageRepository repo;

    public ChatController(MessageRepository repo) { this.repo = repo; }

    @MessageMapping("/chat.send.{room}")
    @SendTo("/topic/room.{room}")
    public MessageDto send(@DestinationVariable String room, @Valid SendMessage payload) {
        Message m = new Message();
        m.setRoom(room);
        m.setUsername(payload.username());
        m.setContent(payload.content());
        m = repo.save(m);
        return MessageDto.from(m);
    }

    @MessageMapping("/chat.typing.{room}")
    @SendTo("/topic/typing.{room}")
    public TypingDto typing(@DestinationVariable String room, TypingDto payload) {
        return payload;
    }
}
