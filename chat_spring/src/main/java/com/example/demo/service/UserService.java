package com.example.demo.service;

import com.example.demo.domain.User;
import com.example.demo.repository.UserDao;
import com.example.demo.token.PasswordHash;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

/**
 * 用户核心业务逻辑：处理登录认证、注册、密码哈希升级以及个人资料并发安全更新。
 */
/**
 * 用户核心业务：处理登录校验、注册、个人资料更新（含并发行锁保护）与旧密码平滑升级。
 */
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserDao users;
    private final PasswordHash passwords;

    /**
     * 校验用户名与密码；若旧账号仍为明文密码，验证通过后自动升级为哈希存储。
     */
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

    /**
     * 注册新用户；用户名已存在时返回 null。
     */
    public User register(String uname, String password) {
        if (users.existsByUname(uname)) {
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

    /**
     * 更新用户资料；使用悲观锁防止并发编辑互相覆盖，修改密码时需校验当前密码。
     */
    @Transactional
    public User updateProfile(long userId, ProfileChanges changes) {
        // 编辑期间锁住这条用户记录，避免两次同时修改互相覆盖。
        User user = users.findForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        String name = changes.uname();
        if (name != null) {
            if (name.isBlank() || name.length() > 255) {
                throw new IllegalArgumentException("请输入 1 到 255 个字符的昵称");
            }
            if (users.existsByUnameAndUidNot(name, userId)) {
                throw new IllegalArgumentException("昵称已存在");
            }
            user.setUname(name);
        }
        String newPassword = changes.password();
        if (newPassword != null && !newPassword.isEmpty()) {
            if (newPassword.length() < 6 || newPassword.length() > 255) {
                throw new IllegalArgumentException("新密码长度须为 6 到 255 个字符");
            }
            if (!passwords.matches(user, changes.currentPassword())) {
                throw new IllegalArgumentException("当前密码错误");
            }
            passwords.setPassword(user, newPassword);
        }
        // 签名、性别和年龄直接使用请求里的值，传入空值可以清空对应资料。
        user.setSignature(changes.signature());
        user.setSex(changes.sex());
        user.setAge(changes.age());
        user.setUpdatedAt(new Date());
        return user;
    }

    public record ProfileChanges(String uname, String signature, String sex, Integer age,
                                 String currentPassword, String password) {}
}
