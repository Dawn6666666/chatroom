package com.example.demo.token;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * 基于 JWT 与 HttpOnly Cookie 的会话管理工具：负责签发、解析和销毁用户登录凭证。
 */
/**
 * JWT 会话凭证工具：负责签发、校验登录 Token，并通过 HttpOnly Cookie 在前后端之间传递。
 */
@Component
public class TokenUtil {
    public static final String USER_ID = "chatroomUserId";
    private static final String COOKIE = "chatroom_session";
    private static final String ISSUER = "chatroom";
    private static final Duration SESSION_LENGTH = Duration.ofHours(10);
    private final Algorithm algorithm;
    private final JWTVerifier verifier;

    // 使用固定密钥时，服务重启后还能识别之前签发且未过期的登录凭证。
    public TokenUtil(@Value("${CHATROOM_JWT_SECRET:}") String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length == 0) {
            key = new byte[32];
            new SecureRandom().nextBytes(key);
        } else if (key.length < 32) {
            throw new IllegalArgumentException("CHATROOM_JWT_SECRET must be at least 32 bytes");
        }
        algorithm = Algorithm.HMAC256(key);
        verifier = JWT.require(algorithm).withIssuer(ISSUER).build();
    }

    // 登录凭证里记录了用户 ID 和到期时间，浏览器后续会用 Cookie 把它带回来。
    public void startSession(HttpServletRequest request, HttpServletResponse response, long uid) {
        String token = JWT.create()
                .withIssuer(ISSUER)
                .withSubject(Long.toString(uid))
                .withExpiresAt(Date.from(Instant.now().plus(SESSION_LENGTH)))
                .sign(algorithm);
        writeCookie(request, response, token, SESSION_LENGTH);
    }

    public void endSession(HttpServletRequest request, HttpServletResponse response) {
        // 把同名 Cookie 的有效期设为 0，浏览器收到后会清除它。
        writeCookie(request, response, "", Duration.ZERO);
    }

    public Long getUserId(HttpServletRequest request) {
        Cookie cookie = WebUtils.getCookie(request, cookieName(request));
        if (cookie == null) return null;
        try {
            // 普通接口和聊天连接都从通过验证的登录凭证里取用户 ID。
            long uid = Long.parseLong(verifier.verify(cookie.getValue()).getSubject());
            return uid > 0 ? uid : null;
        } catch (JWTVerificationException | NumberFormatException ex) {
            return null;
        }
    }

    private void writeCookie(HttpServletRequest request, HttpServletResponse response, String value, Duration maxAge) {
        // 接口和聊天连接在浏览器看到的地址里都以 /api 开头。
        ResponseCookie cookie = ResponseCookie.from(cookieName(request), value)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Strict")
                .path("/api")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String cookieName(HttpServletRequest request) {
        return request.isSecure() ? "__Secure-" + COOKIE : COOKIE;
    }
}
