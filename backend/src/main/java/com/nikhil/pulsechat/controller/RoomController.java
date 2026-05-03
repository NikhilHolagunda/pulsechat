package com.nikhil.pulsechat.controller;

import com.nikhil.pulsechat.dto.MessageDto;
import com.nikhil.pulsechat.repo.MessageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final MessageRepository repo;

    public RoomController(MessageRepository repo) { this.repo = repo; }

    @GetMapping("/{room}/messages")
    public List<MessageDto> recent(@PathVariable String room,
                                   @RequestParam(defaultValue = "50") int limit) {
        var page = PageRequest.of(0, Math.min(limit, 200));
        var rows = repo.findRecent(room, page);
        // return chronological for display
        return rows.stream().sorted((a, b) -> a.getId().compareTo(b.getId())).map(MessageDto::from).toList();
    }

    @GetMapping
    public List<String> rooms() {
        return List.of("general", "random", "tech", "music");
    }
}
