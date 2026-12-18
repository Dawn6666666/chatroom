package com.example.demo.controller;

import com.example.demo.service.RoomService;
import com.example.demo.token.TokenUtil;
import com.example.demo.utils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 群聊房间管理接口：提供按编号/关键词搜索、加入/退出群聊、创建群聊以及查询已加入群聊列表。
 */
/**
 * 群聊房间管理接口：提供房间搜索、加入/退出群聊、创建群聊及查询用户已加入群聊列表。
 */
@RestController
@RequestMapping("/chatroom")
@RequiredArgsConstructor
public class ChatRoomController {
    private final RoomService rooms;

    /**
     * 按群聊编号精确查询群聊信息。
     */
    @GetMapping("/searchrooms")
    public Result<List<Object[]>> searchRooms(@RequestParam Integer roomId) {
        return Result.success(rooms.searchById(roomId));
    }

    /**
     * 按群聊名称关键词模糊搜索群聊。
     */
    @GetMapping(value = "/searchrooms", params = "keyword")
    public Result<List<Object[]>> searchRoomsByKeyword(@RequestParam String keyword) {
        return Result.success(rooms.search(keyword));
    }

    @PostMapping("/getrooms")
    public Result<Long> getDefaultRoom(@RequestAttribute(TokenUtil.USER_ID) long uid) {
        // 进入聊天室时尝试加入已有的默认群，接口返回的是当前用户 ID。
        rooms.joinDefaultRoom(uid);
        return Result.success(uid);
    }

    /**
     * 查询当前用户已加入的所有群聊编号列表。
     */
    @GetMapping("/user-rooms")
    public Result<List<Integer>> getUserRooms(@RequestAttribute(TokenUtil.USER_ID) long uid) {
        return Result.success(rooms.getRoomIds(uid));
    }

    /**
     * 加入指定群聊；若群聊不存在则由业务层抛出异常并返回 400。
     */
    @PostMapping("/joinrooms")
    public Result<String> addUserRoom(@RequestAttribute(TokenUtil.USER_ID) long uid, @RequestParam int roomId) {
        try {
            rooms.joinRoom(uid, roomId);
            return Result.success("已加入群聊");
        } catch (IllegalArgumentException e) {
            return Result.error("400", e.getMessage());
        }
    }

    /**
     * 退出指定群聊；未加入该群聊时返回 400 提示。
     */
    @PostMapping("/leaverooms")
    public Result<String> leaveUserRoom(@RequestAttribute(TokenUtil.USER_ID) long uid, @RequestParam int roomId) {
        return rooms.leaveRoom(uid, roomId)
                ? Result.success("已退出群聊")
                : Result.error("400", "用户不在聊天室");
    }

    /**
     * 创建新群聊并将创建者自动加入该群；群聊名称去首尾空格后不可为空且不超过 255 字符。
     */
    @PostMapping("/createRooms")
    public Result<Integer> createUserRooms(@RequestAttribute(TokenUtil.USER_ID) long uid, @RequestParam String roomName) {
        String name = roomName.trim();
        if (name.isEmpty() || name.length() > 255) return Result.error("400", "请输入群聊名称，长度不能超过 255 字符");
        Integer roomId = rooms.createRoom(uid, name);
        return roomId == null ? Result.error("409", "该聊天室已存在") : Result.success(roomId, "群聊已创建");
    }
}
