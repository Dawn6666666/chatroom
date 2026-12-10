package com.example.demo.repository;

import com.example.demo.domain.RoomFiles;
import com.example.demo.domain.RoomFilesId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomsFileDao extends JpaRepository<RoomFiles, RoomFilesId> {
    boolean existsByRoomId_RoomIdAndFileId_FileId(int roomId, int fileId);
}
