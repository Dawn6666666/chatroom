package com.example.demo.repository;

import com.example.demo.domain.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageDao extends JpaRepository<Message, Integer> {
    Page<Message> findByRoom_RoomId(int roomId, Pageable pageable);
}
