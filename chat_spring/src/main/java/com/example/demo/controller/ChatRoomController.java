package com.example.demo.controller;

import com.example.demo.service.RoomService;
import com.example.demo.token.TokenUtil;
import com.example.demo.utils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/chatroom")
@RequiredArgsConstructor
public class ChatRoomController {
    private final RoomService rooms;

    @GetMapping("/searchrooms")
    public Result<List<Object[]>> searchRooms(@RequestParam Integer roomId) {
        return Result.success(rooms.searchById(roomId));
    }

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

    @GetMapping("/user-rooms")
    public Result<List<Integer>> getUserRooms(@RequestAttribute(TokenUtil.USER_ID) long uid) {
        return Result.success(rooms.getRoomIds(uid));
    }

    @PostMapping("/joinrooms")
    public Result<String> addUserRoom(@RequestAttribute(TokenUtil.USER_ID) long uid, @RequestParam int roomId) {
        try {
            rooms.joinRoom(uid, roomId);
            return Result.success("已加入群聊");
        } catch (IllegalArgumentException e) {
            return Result.error("400", e.getMessage());
        }
    }

    @PostMapping("/leaverooms")
    public Result<String> leaveUserRoom(@RequestAttribute(TokenUtil.USER_ID) long uid, @RequestParam int roomId) {
        return rooms.leaveRoom(uid, roomId)
                ? Result.success("已退出群聊")
                : Result.error("400", "用户不在聊天室");
    }

    @PostMapping("/createRooms")
    public Result<Integer> createUserRooms(@RequestAttribute(TokenUtil.USER_ID) long uid, @RequestParam String roomName) {
        String name = roomName.trim();
        if (name.isEmpty() || name.length() > 255) return Result.error("400", "请输入群聊名称，长度不能超过 255 字符");
        Integer roomId = rooms.createRoom(uid, name);
        return roomId == null ? Result.error("409", "该聊天室已存在") : Result.success(roomId, "群聊已创建");
    }
}
