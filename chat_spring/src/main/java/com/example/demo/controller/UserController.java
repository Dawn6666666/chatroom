package com.example.demo.controller;

import com.example.demo.domain.User;
import com.example.demo.service.UserService;
import com.example.demo.token.TokenUtil;
import com.example.demo.utils.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户认证与基础信息接口：处理登录、注册、退出登录以及当前用户头像查询。
 */
/**
 * 用户认证与基础信息接口：负责登录、注册、退出登录以及获取当前用户头像。
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService users;
    private final TokenUtil tokens;

    /**
     * 校验账号密码并签发会话 Cookie，供后续 HTTP 请求与 WebSocket 握手鉴权使用。
     */
    @PostMapping("/login")
    public Result<User> login(@RequestParam String uname, @RequestParam String password,
                              HttpServletRequest request, HttpServletResponse response) {
        User user = users.login(uname, password);
        if (user == null) return Result.error("401", "账号或密码错误");
        tokens.startSession(request, response, user.getUid());
        return Result.success(user, "登录成功");
    }

    /**
     * 注册新用户并自动登录；昵称与密码均限制在 255 字符以内以匹配数据库字段长度。
     */
    @PostMapping("/register")
    public Result<User> register(@RequestBody Registration registration,
                                 HttpServletRequest request, HttpServletResponse response) {
        String name = registration.uname() == null ? "" : registration.uname();
        String password = registration.password();
        if (name.isBlank() || name.length() > 255 || password == null || password.isEmpty() || password.length() > 255) {
            return Result.error("400", "请输入昵称和密码，长度不能超过 255 字符");
        }
        User user = users.register(name, password);
        if (user == null) return Result.error("409", "昵称已存在");
        tokens.startSession(request, response, user.getUid());
        return Result.success(user, "注册成功");
    }

    /**
     * 清除服务端会话与客户端认证 Cookie。
     */
    @PostMapping("/logout")
    public Result<String> logout(HttpServletRequest request, HttpServletResponse response) {
        tokens.endSession(request, response);
        return Result.success("已退出登录");
    }

    /**
     * 获取当前登录用户的头像地址；uid 由 TokenInterceptor 从已认证会话中注入。
     */
    @GetMapping("/get_avatar")
    public Result<String> getAvatar(@RequestAttribute(TokenUtil.USER_ID) long uid) {
        String avatarUrl = users.getAvatarUrl(uid);
        return avatarUrl == null ? Result.error("404", "用户不存在") : Result.success(avatarUrl);
    }

    public record Registration(String uname, String password) {}
}
