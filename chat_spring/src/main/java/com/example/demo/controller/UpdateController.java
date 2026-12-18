package com.example.demo.controller;

import com.example.demo.domain.User;
import com.example.demo.service.UserService;
import com.example.demo.token.TokenUtil;
import com.example.demo.utils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户资料更新与详情查询接口。
 */
/**
 * 用户个人资料接口：支持修改个人资料以及查询当前登录用户的详细信息。
 */
@RestController
@RequestMapping("/update")
@RequiredArgsConstructor
public class UpdateController {
    private final UserService users;

    /**
     * 更新当前登录用户的个人资料（如昵称、密码、邮箱、签名等）。
     */
    @PostMapping("/userInfo")
    public Result<User> updateUser(@RequestAttribute(TokenUtil.USER_ID) long uid,
                                   @RequestBody UserService.ProfileChanges changes) {
        try {
            return Result.success(users.updateProfile(uid, changes), "更新信息成功");
        } catch (IllegalArgumentException e) {
            return Result.error("400", e.getMessage());
        }
    }

    /**
     * 查询指定用户的详细资料；出于隐私控制，仅允许本人查询自己的资料。
     */
    @GetMapping("/user/details/{uid}")
    public Result<User> getUserDetails(@RequestAttribute(TokenUtil.USER_ID) long signedInUid, @PathVariable long uid) {
        if (signedInUid != uid) return Result.error("403", "只能查看自己的资料");
        User user = users.getUserById(uid);
        return user == null ? Result.error("404", "用户不存在") : Result.success(user);
    }
}
