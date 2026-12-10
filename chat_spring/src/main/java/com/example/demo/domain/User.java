package com.example.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.util.Date;

@Getter
@Setter
@Entity
@Table(name = "user")
@DynamicUpdate
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long uid;

    private String uname;

    @Column(name = "avatar_url", length = 10000, nullable = false)
    private String avatarUrl = "";

    @JsonIgnore
    private String password;

    // 老账号的密码会在首次成功登录后升级为哈希值。
    @JsonIgnore
    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean passwordHashed;

    @Column(columnDefinition = "text")
    private String signature;

    @Column(length = 10)
    private String sex;

    @Column(name = "created_at", updatable = false)
    private Date createdAt;

    @Column(name = "updated_at")
    private Date updatedAt;

    private Integer age;
}
