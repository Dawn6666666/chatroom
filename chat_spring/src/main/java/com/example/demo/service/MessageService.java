package com.example.demo.service;

import com.example.demo.domain.FileData;
import com.example.demo.domain.Message;
import com.example.demo.domain.Rooms;
import com.example.demo.domain.User;
import com.example.demo.repository.MessageDao;
import com.example.demo.repository.RoomsDao;
import com.example.demo.repository.RoomsFileDao;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Optional;

/**
 * 消息持久化与查询服务：负责分页读取历史消息，以及在 WebSocket 广播前校验并保存新消息。
 */
/**
 * 消息核心业务：提供按房间分页查询历史消息，以及校验附件归属后持久化新消息。
 */
@Service
@RequiredArgsConstructor
public class MessageService {
    private final MessageDao messages;
    private final RoomsDao rooms;
    private final UserService users;
    private final RoomsFileDao roomFiles;

    /**
     * 按群聊编号分页查询历史消息。
     */
    public Page<Message> getMessagesByRoom(int roomId, int page, int size) {
        return messages.findByRoom_RoomId(roomId, PageRequest.of(page, size));
    }

    // 保存成功后把消息交回给 WebSocket 广播。返回空结果时，WebSocket 会跳过这条消息。
    @Transactional
    public Optional<Message> saveMessage(long userId, int roomId, String content, String fileUrl) {
        if (!StringUtils.hasText(content)) {
            return Optional.empty();
        }

        FileData file = null;
        if (StringUtils.hasText(fileUrl)) {
            // 附件必须由发消息的人上传，并且属于当前群聊。
            file = roomFiles.findAttachment(roomId, userId, fileUrl).orElse(null);
            if (file == null) {
                return Optional.empty();
            }
        }

        User user = users.getUserById(userId);
        Rooms room = rooms.findById(roomId).orElse(null);
        if (user == null || room == null) {
            return Optional.empty();
        }

        Message message = new Message();
        message.setUser(user);
        message.setRoom(room);
        message.setMessageContent(content);
        message.setMessageType(file == null ? "text" : file.getFileType());
        message.setFileData(file);
        return Optional.of(messages.save(message));
    }
}
