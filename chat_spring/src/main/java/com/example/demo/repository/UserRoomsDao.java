package com.example.demo.repository;

import com.example.demo.domain.UserRooms;
import com.example.demo.domain.UserRoomsId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRoomsDao extends JpaRepository<UserRooms, UserRoomsId> {
    boolean existsByUid_UidAndRoomId_RoomId(long uid, int roomId);

    @Query("select m.roomId.roomId from UserRooms m where m.uid.uid = :userId")
    List<Integer> findRoomIdsByUserId(@Param("userId") long userId);

    @Modifying
    @Query("delete from UserRooms m where m.uid.uid = :userId and m.roomId.roomId = :roomId")
    int deleteMembership(@Param("userId") long userId, @Param("roomId") int roomId);
}
