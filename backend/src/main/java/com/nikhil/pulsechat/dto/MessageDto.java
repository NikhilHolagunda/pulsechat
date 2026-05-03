package com.nikhil.pulsechat.dto;

import com.nikhil.pulsechat.model.Message;
import java.time.OffsetDateTime;

public record MessageDto(Long id, String room, String username, String content, OffsetDateTime createdAt) {
    public static MessageDto from(Message m) {
        return new MessageDto(m.getId(), m.getRoom(), m.getUsername(), m.getContent(), m.getCreatedAt());
    }
}
