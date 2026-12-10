package com.example.demo.token;

import com.example.demo.domain.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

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
        // Keep long existing passwords intact instead of letting BCrypt truncate them.
        return fitsBcrypt(password) ? bcrypt.encode(password) : LONG_HASH_PREFIX + pbkdf2.encode(password);
    }

    public boolean matches(User user, String password) {
        String saved = user.getPassword();
        if (saved == null || password == null) return false;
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
