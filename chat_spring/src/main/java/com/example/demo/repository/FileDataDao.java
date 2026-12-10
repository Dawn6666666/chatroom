package com.example.demo.repository;

import com.example.demo.domain.FileData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FileDataDao extends JpaRepository<FileData, Integer> {
    Optional<FileData> findByFilePath(String filePath);
}
