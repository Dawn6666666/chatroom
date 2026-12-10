package com.example.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@Entity
@Table(name = "filedata")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class FileData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer fileId;

    @ManyToOne
    @JoinColumn(name = "uid", nullable = false)
    private User uid;

    @Column(nullable = false)
    private String fileName;

    // 带签名的下载链接可能超过普通字符串列的默认长度。
    @Column(nullable = false, length = 4096)
    private String filePath;

    @Column(nullable = false)
    private String fileType;

    @Column(name = "is_avatar", columnDefinition = "tinyint(1) default 0")
    private Boolean avatar;

    @Column(name = "uploaded_at", updatable = false)
    private Date uploadedAt;

    @Column(columnDefinition = "varchar(50) default 'active'")
    private String status;
}
