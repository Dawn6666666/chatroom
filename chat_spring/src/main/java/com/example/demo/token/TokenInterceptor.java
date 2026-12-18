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

/**
 * 全局 HTTP 请求拦截器：负责 CSRF 防护（校验 X-Requested-With 请求头）、公开路径放行及 JWT 会话鉴权。
 */
/**
 * 全局认证拦截器：校验非公开接口的登录 Cookie 与写请求的自定义请求头，防止未授权访问和跨站表单提交。
 */
@Component
public class TokenInterceptor implements HandlerInterceptor {
    // 登录凭证失效后也能调用退出接口，让浏览器清除之前保存的 Cookie。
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
        // 前端发送写入请求时会加这个请求头，用来区分其他网站提交的普通表单。
        if (!HttpMethod.GET.matches(method) && !HttpMethod.HEAD.matches(method)
                && !"XMLHttpRequest".equals(request.getHeader("X-Requested-With"))) {
            return reject(response, HttpServletResponse.SC_FORBIDDEN, "请求来源无效");
        }
        if (PUBLIC_PATHS.contains(request.getServletPath())) return true;

        Long uid = tokens.getUserId(request);
        if (uid == null) return reject(response, HttpServletResponse.SC_UNAUTHORIZED, "请重新登录");
        // 后续接口通过 @RequestAttribute 取这里放进去的用户 ID。
        request.setAttribute(TokenUtil.USER_ID, uid);
        return true;
    }

    /**
     * 统一返回 JSON 格式的鉴权/校验失败响应，与前端 Result 结构保持一致。
     */
    private boolean reject(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        json.writeValue(response.getWriter(), Result.error(Integer.toString(status), message));
        return false;
    }
}
