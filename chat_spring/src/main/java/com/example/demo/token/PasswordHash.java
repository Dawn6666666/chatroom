package com.example.demo.token;

import com.example.demo.domain.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * 密码哈希与校验工具：72 字节以内使用 BCrypt，超长密码自动切换为 PBKDF2，同时兼容旧版明文账号的平滑升级。
 */
/**
 * 密码哈希工具：72 字节以内使用 BCrypt，超长密码使用 PBKDF2，并兼容旧账号明文密码的平滑校验。
 */
@Component
public class PasswordHash {
    private static final String LONG_HASH_PREFIX = "{pbkdf2}";
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
    private final Pbkdf2PasswordEncoder pbkdf2 = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();

    public void setPassword(User user, String password) {
        user.setPassword(encode(password));
        user.setPasswordHashed(true);
    }

    public String encode(String password) {
        // BCrypt 最多读取 72 字节，超出这个长度的密码用 PBKDF2 完整处理。
        return fitsBcrypt(password) ? bcrypt.encode(password) : LONG_HASH_PREFIX + pbkdf2.encode(password);
    }

    public boolean matches(User user, String password) {
        String saved = user.getPassword();
        if (saved == null || password == null) return false;
        // 旧账号先按数据库里的原值核对，登录成功后由 UserService 更新成哈希值。
        if (!user.isPasswordHashed()) return saved.equals(password);
        if (saved.startsWith(LONG_HASH_PREFIX)) {
            return pbkdf2.matches(password, saved.substring(LONG_HASH_PREFIX.length()));
        }
        return fitsBcrypt(password) && bcrypt.matches(password, saved);
    }

    private boolean fitsBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
