package com.example.demo.service;

import com.example.demo.domain.FileData;
import com.example.demo.domain.Message;
import com.example.demo.domain.Rooms;
import com.example.demo.domain.User;
import com.example.demo.repository.FileDataDao;
import com.example.demo.repository.MessageDao;
import com.example.demo.repository.RoomsDao;
import com.example.demo.repository.RoomsFileDao;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MessageService {
    private final MessageDao messages;
    private final RoomsDao rooms;
    private final UserService users;
    private final FileDataDao files;
    private final RoomsFileDao roomFiles;

    public Page<Message> getMessagesByRoom(int roomId, int page, int size) {
        return messages.findByRoom_RoomId(roomId, PageRequest.of(page, size));
    }

    @Transactional
    public Optional<Message> saveMessage(long userId, int roomId, String content, String fileUrl) {
        if (content == null || content.isBlank()) {
            return Optional.empty();
        }

        FileData file = null;
        if (fileUrl != null && !fileUrl.isBlank()) {
            // 附件必须由发消息的人上传，并且属于当前群聊。
            file = files.findByFilePath(fileUrl).orElse(null);
            if (file == null || file.getUid().getUid() != userId
                    || !roomFiles.existsByRoomId_RoomIdAndFileId_FileId(roomId, file.getFileId())) {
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
