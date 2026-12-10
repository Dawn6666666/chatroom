package com.example.demo.controller;

import com.example.demo.domain.Message;
import com.example.demo.service.MessageService;
import com.example.demo.service.RoomService;
import com.example.demo.token.TokenUtil;
import com.example.demo.utils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class MessageController {
    private final MessageService messages;
    private final RoomService rooms;

    // 历史消息按页读取，页码从 0 开始。新消息由 WebSocket 实时送达。
    @GetMapping("/messages")
    public Result<Page<Message>> getMessages(@RequestAttribute(TokenUtil.USER_ID) long uid, @RequestParam Integer roomId,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "50") int size) {
        if (!rooms.isMember(uid, roomId)) return Result.error("403", "请先加入群聊");
        return Result.success(messages.getMessagesByRoom(roomId, page, size));
    }
}
