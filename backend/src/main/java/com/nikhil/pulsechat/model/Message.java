package com.nikhil.pulsechat.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "messages")
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String room;

    @Column(nullable = false, length = 64)
    private String username;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public String getRoom() { return room; }
    public void setRoom(String r) { this.room = r; }
    public String getUsername() { return username; }
    public void setUsername(String u) { this.username = u; }
    public String getContent() { return content; }
    public void setContent(String c) { this.content = c; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
