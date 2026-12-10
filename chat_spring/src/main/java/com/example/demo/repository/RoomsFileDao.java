package com.example.demo.repository;

import com.example.demo.domain.FileData;
import com.example.demo.domain.RoomFiles;
import com.example.demo.domain.RoomFilesId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoomsFileDao extends JpaRepository<RoomFiles, RoomFilesId> {
    @Query("""
            select file from RoomFiles link join link.fileId file
            where link.roomId.roomId = :roomId and file.uid.uid = :userId and file.filePath = :url
            """)
    Optional<FileData> findAttachment(@Param("roomId") int roomId, @Param("userId") long userId,
                                      @Param("url") String url);
}
