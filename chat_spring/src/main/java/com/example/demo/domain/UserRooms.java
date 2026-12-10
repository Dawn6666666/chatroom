package com.example.demo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@Entity
@Table(name = "user_rooms")
@IdClass(UserRoomsId.class)
public class UserRooms {
    // 用户和群聊一起标识一条成员记录。
    @Id
    @ManyToOne
    @JoinColumn(name = "uid", nullable = false)
    private User uid;

    @Id
    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private Rooms roomId;

    @Column(name = "joined_at", updatable = false)
    private Date joinedAt;

    @Column(name = "is_active", columnDefinition = "tinyint(1) default 1")
    private Boolean active;
}
