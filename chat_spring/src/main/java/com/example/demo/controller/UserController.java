package com.example.demo.controller;

import com.example.demo.domain.User;
import com.example.demo.service.UserService;
import com.example.demo.token.TokenUtil;
import com.example.demo.utils.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService users;
    private final TokenUtil tokens;

    @PostMapping("/login")
    public Result<User> login(@RequestParam String uname, @RequestParam String password,
                              HttpServletRequest request, HttpServletResponse response) {
        User user = users.login(uname, password);
        if (user == null) return Result.error("401", "账号或密码错误");
        tokens.startSession(request, response, user.getUid());
        return Result.success(user, "登录成功");
    }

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

    @PostMapping("/logout")
    public Result<String> logout(HttpServletRequest request, HttpServletResponse response) {
        tokens.endSession(request, response);
        return Result.success("已退出登录");
    }

    @GetMapping("/get_avatar")
    public Result<String> getAvatar(@RequestAttribute(TokenUtil.USER_ID) long uid) {
        String avatarUrl = users.getAvatarUrl(uid);
        return avatarUrl == null ? Result.error("404", "用户不存在") : Result.success(avatarUrl);
    }

    public record Registration(String uname, String password) {}
}
