package com.example.demo.repository;

import com.example.demo.domain.FileData;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileDataDao extends JpaRepository<FileData, Integer> {
}
