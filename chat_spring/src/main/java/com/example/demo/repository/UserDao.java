package com.example.demo.repository;

import com.example.demo.domain.User;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserDao extends JpaRepository<User, Long> {
    User findByUid(long uid);

    User findByUname(String uname);

    boolean existsByUname(String uname);

    boolean existsByUnameAndUidNot(String uname, long uid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.uid = :uid")
    Optional<User> findForUpdate(@Param("uid") long uid);

    // 仅在密码仍是旧格式时升级，避免覆盖用户刚设置的新密码。
    @Modifying
    @Transactional
    @Query("update User u set u.password = :hash, u.passwordHashed = true where u.uid = :uid and u.passwordHashed = false")
    void upgradePassword(@Param("uid") long uid, @Param("hash") String hash);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.avatarUrl = :avatarUrl WHERE u.uid = :uid")
    int updateAvatarUrl(@Param("uid") long uid, @Param("avatarUrl") String avatarUrl);

    @Query("SELECT u.avatarUrl FROM User u WHERE u.uid = :uid")
    String findAvatarUrlByUid(@Param("uid") long uid);
}
