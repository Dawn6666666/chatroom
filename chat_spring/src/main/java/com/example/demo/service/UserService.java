package com.example.demo.service;

import com.example.demo.domain.User;
import com.example.demo.repository.UserDao;
import com.example.demo.token.PasswordHash;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserDao users;
    private final PasswordHash passwords;

    public User login(String uname, String password) {
        User user = users.findByUname(uname);
        if (user == null || !passwords.matches(user, password)) {
            return null;
        }
        if (!user.isPasswordHashed()) {
            // 老账号验证成功后，直接更新数据库里的密码。
            users.upgradePassword(user.getUid(), passwords.encode(password));
        }
        return user;
    }

    public User register(String uname, String password) {
        if (users.findByUname(uname) != null) {
            return null;
        }
        User user = new User();
        user.setUname(uname);
        passwords.setPassword(user, password);
        return users.save(user);
    }

    public String getAvatarUrl(long userId) {
        return users.findAvatarUrlByUid(userId);
    }

    public User getUserById(long userId) {
        return users.findByUid(userId);
    }

    @Transactional
    public User updateProfile(long userId, ProfileChanges changes) {
        // 编辑期间锁住这条用户记录，避免两次同时修改互相覆盖。
        User user = users.findForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        if (changes.uname() != null) {
            String name = changes.uname();
            if (name.isBlank() || name.length() > 255) {
                throw new IllegalArgumentException("请输入 1 到 255 个字符的昵称");
            }
            User existing = users.findByUname(name);
            if (existing != null && existing.getUid() != userId) {
                throw new IllegalArgumentException("昵称已存在");
            }
            user.setUname(name);
        }
        if (changes.password() != null && !changes.password().isEmpty()) {
            if (changes.password().length() < 6 || changes.password().length() > 255) {
                throw new IllegalArgumentException("新密码长度须为 6 到 255 个字符");
            }
            if (!passwords.matches(user, changes.currentPassword())) {
                throw new IllegalArgumentException("当前密码错误");
            }
            passwords.setPassword(user, changes.password());
        }
        user.setSignature(changes.signature());
        user.setSex(changes.sex());
        user.setAge(changes.age());
        user.setUpdatedAt(new Date());
        return user;
    }

    public record ProfileChanges(String uname, String signature, String sex, Integer age,
                                 String currentPassword, String password) {}
}
