package com.example.demo.service;

import com.example.demo.domain.Rooms;
import com.example.demo.domain.User;
import com.example.demo.domain.UserRooms;
import com.example.demo.repository.RoomsDao;
import com.example.demo.repository.UserDao;
import com.example.demo.repository.UserRoomsDao;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

/**
 * 群聊房间业务逻辑：处理群聊搜索、加入/退出群聊、创建群聊及成员关系维护。
 */
/**
 * 群聊房间核心业务：负责房间搜索、默认群聊加入、成员关系校验与创建群聊。
 */
@Service
@Transactional
@RequiredArgsConstructor
public class RoomService {
    private static final String DEFAULT_ROOM_NAME = "默认群聊";

    private final RoomsDao rooms;
    private final UserDao users;
    private final UserRoomsDao memberships;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<Object[]> searchById(int roomId) {
        return rooms.findRoomSummary(roomId);
    }

    @Transactional(readOnly = true)
    public List<Object[]> search(String keyword) {
        String term = keyword.strip();
        // 数字既可能是房间 ID，也可能是群名，两个条件都参与搜索。
        return term.isEmpty() ? List.of() : rooms.searchRoomSummaries(term, roomIdFrom(term));
    }

    /**
     * 将搜索关键词解析为群聊编号（支持纯数字或带 # 前缀），无法解析时返回 null。
     */
    private static Integer roomIdFrom(String term) {
        String id = term.startsWith("#") ? term.substring(1) : term;
        try {
            return Integer.valueOf(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Transactional(readOnly = true)
    public List<Integer> getRoomIds(long userId) {
        return memberships.findRoomIdsByUserId(userId);
    }

    @Transactional(readOnly = true)
    public boolean isMember(long userId, int roomId) {
        return memberships.existsByUid_UidAndRoomId_RoomId(userId, roomId);
    }

    public void joinDefaultRoom(long userId) {
        // 使用数据库里已有的默认群聊，用户已经加入时直接返回。
        Rooms room = rooms.findFirstByRoomName(DEFAULT_ROOM_NAME);
        if (room == null) {
            return;
        }
        User user = users.findByUid(userId);
        if (user != null && !isMember(userId, room.getRoomId())) {
            addMember(user, room);
        }
    }

    /**
     * 将用户加入指定群聊；用户/房间不存在或已在群聊中时抛出 IllegalArgumentException。
     */
    public void joinRoom(long userId, int roomId) {
        User user = users.findByUid(userId);
        Rooms room = rooms.findById(roomId).orElse(null);
        if (user == null || room == null) {
            throw new IllegalArgumentException("用户或房间不存在");
        }
        if (isMember(userId, roomId)) {
            throw new IllegalArgumentException("用户已经在聊天室中");
        }
        addMember(user, room);
    }

    public boolean leaveRoom(long userId, int roomId) {
        // 用删除的行数判断用户之前是不是这个群的成员。
        return memberships.deleteMembership(userId, roomId) > 0;
    }

    /**
     * 创建新群聊并自动将创建者设为群成员；同一用户下存在同名群聊时返回 null。
     */
    public Integer createRoom(long userId, String roomName) {
        User creator = users.findById(userId).orElseThrow();
        // 群名按创建者检查，不同用户可以创建同名群。
        if (rooms.existsByRoomNameAndCreatedBy(roomName, creator)) {
            return null;
        }

        Date now = new Date();
        Rooms room = new Rooms();
        room.setRoomName(roomName);
        room.setCreatedBy(creator);
        room.setCreatedAt(now);
        room.setUpdatedAt(now);
        Rooms savedRoom = rooms.save(room);
        // 创建群聊时自动把创建者加入群聊，两条记录一起保存。
        addMember(creator, savedRoom);
        return savedRoom.getRoomId();
    }

    private void addMember(User user, Rooms room) {
        UserRooms membership = new UserRooms();
        membership.setUid(user);
        membership.setRoomId(room);
        // persist 会插入新记录，同一个用户和群聊只能对应一条成员记录。
        entityManager.persist(membership);
    }
}
