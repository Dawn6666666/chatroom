package com.example.demo.token;

import com.example.demo.utils.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

@Component
public class TokenInterceptor implements HandlerInterceptor {
    private static final Set<String> PUBLIC_PATHS = Set.of("/user/login", "/user/register", "/user/logout");
    private final TokenUtil tokens;
    private final ObjectMapper json;

    public TokenInterceptor(TokenUtil tokens, ObjectMapper json) {
        this.tokens = tokens;
        this.json = json;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String method = request.getMethod();
        if (HttpMethod.OPTIONS.matches(method)) return true;
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        // Forms from another origin cannot set this header, and the API has no cross-origin CORS policy.
        if (!HttpMethod.GET.matches(method) && !HttpMethod.HEAD.matches(method)
                && !"XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return reject(response, HttpServletResponse.SC_FORBIDDEN, "请求来源无效");
        }
        if (PUBLIC_PATHS.contains(request.getServletPath())) return true;

        Long uid = tokens.getUserId(request);
        if (uid == null) return reject(response, HttpServletResponse.SC_UNAUTHORIZED, "请重新登录");
        request.setAttribute(TokenUtil.USER_ID, uid);
        return true;
    }

    private boolean reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(response.getWriter(), Result.error(Integer.toString(status), message));
        return false;
    }
}
