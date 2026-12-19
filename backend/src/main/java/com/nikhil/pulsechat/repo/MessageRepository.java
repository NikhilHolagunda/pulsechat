package com.nikhil.pulsechat.repo;

import com.nikhil.pulsechat.model.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    @Query("SELECT m FROM Message m WHERE m.room = :room ORDER BY m.createdAt DESC, m.id DESC")
    List<Message> findRecent(@Param("room") String room, Pageable pageable);
}
