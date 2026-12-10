package com.example.demo.repository;

import com.example.demo.domain.Rooms;
import com.example.demo.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RoomsDao extends JpaRepository<Rooms, Integer> {
    Rooms findFirstByRoomName(String roomName);

    boolean existsByRoomNameAndCreatedBy(String roomName, User createdBy);

    // 前端按 [群聊 ID, 群名] 读取每一条搜索结果。
    @Query("select r.roomId, r.roomName from Rooms r where r.roomId = :roomId")
    List<Object[]> findRoomSummary(@Param("roomId") int roomId);

    @Query("""
            select r.roomId, r.roomName from Rooms r
            where r.roomId = :roomId or locate(lower(:keyword), lower(r.roomName)) > 0
            order by case when r.roomId = :roomId then 0 when lower(r.roomName) = lower(:keyword) then 1 else 2 end,
                     r.roomId
            """)
    List<Object[]> searchRoomSummaries(@Param("keyword") String keyword, @Param("roomId") Integer roomId);
}
