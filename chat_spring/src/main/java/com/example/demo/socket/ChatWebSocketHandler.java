package com.example.demo.socket;

import com.example.demo.domain.FileData;
import com.example.demo.domain.Message;
import com.example.demo.domain.User;
import com.example.demo.service.MessageService;
import com.example.demo.service.RoomService;
import com.example.demo.socket.ChatHandshakeInterceptor.ChatConnection;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {
    private static final Logger logger = LoggerFactory.getLogger(ChatWebSocketHandler.class);
    private final MessageService messages;
    private final RoomService rooms;
    private final ObjectMapper json;
    // 按群聊记录在线连接，同一个用户打开多个标签页会有多个连接。
    private final ConcurrentHashMap<Integer, Set<WebSocketSession>> roomSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        roomSessions.compute(connection(session).roomId(), (room, sessions) -> {
            if (sessions == null) sessions = ConcurrentHashMap.newKeySet();
            sessions.add(session);
            return sessions;
        });
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        roomSessions.computeIfPresent(connection(session).roomId(), (room, sessions) -> {
            sessions.remove(session);
            // 最后一个连接关闭后，把这个群聊从在线连接列表移除。
            return sessions.isEmpty() ? null : sessions;
        });
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage frame) throws IOException {
        ChatConnection connection = connection(session);
        int roomId = connection.roomId();
        if (!rooms.isMember(connection.userId(), roomId)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        Incoming incoming;
        try {
            incoming = json.readValue(frame.getPayload(), Incoming.class);
        } catch (JsonProcessingException e) {
            // 这一条消息的格式无法读取，连接仍可继续接收下一条消息。
            return;
        }
        if (incoming == null) {
            return;
        }

        Optional<Message> saved = messages.saveMessage(connection.userId(), roomId, incoming.msg(), incoming.fileUrl());
        // 先保存历史，再把同一条消息发给群里的在线成员。
        if (saved.isPresent()) {
            broadcast(roomId, new TextMessage(json.writeValueAsString(Outgoing.from(saved.get()))));
        }
    }

    private void broadcast(int roomId, TextMessage message) {
        for (WebSocketSession session : roomSessions.getOrDefault(roomId, Set.of())) {
            try {
                // 同一个连接一次只发送一条消息，避免多人同时发言时互相打断。
                synchronized (session) {
                    if (!session.isOpen()) continue;
                    // 用户退出群聊后，浏览器里的旧连接可能还开着。
                    if (!rooms.isMember(connection(session).userId(), roomId)) {
                        session.close(CloseStatus.POLICY_VIOLATION);
                    } else {
                        session.sendMessage(message);
                    }
                }
            } catch (IOException e) {
                logger.debug("Could not deliver chat message to session " + session.getId(), e);
            }
        }
    }

    private static ChatConnection connection(WebSocketSession session) {
        return (ChatConnection) session.getAttributes().get(ChatHandshakeInterceptor.CONNECTION);
    }

    // 浏览器发来正文和可选的文件链接，发送者和文件详情由服务端补齐。
    private record Incoming(String msg, String fileUrl) {}
    private record Outgoing(long userId, String username, String avatar, String msg,
                            String fileUrl, String fileType, String fileName) {
        static Outgoing from(Message message) {
            User sender = message.getUser();
            FileData file = message.getFileData();
            return new Outgoing(sender.getUid(), sender.getUname(), sender.getAvatarUrl(), message.getMessageContent(),
                    file == null ? null : file.getFilePath(), file == null ? null : file.getFileType(),
                    file == null ? null : file.getFileName());
        }
    }
}
