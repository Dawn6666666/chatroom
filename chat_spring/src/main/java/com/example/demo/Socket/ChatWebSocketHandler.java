package com.example.demo.Socket;

import com.example.demo.domain.FileData;
import com.example.demo.domain.Message;
import com.example.demo.domain.User;
import com.example.demo.service.MessageService;
import com.example.demo.service.RoomService;
import com.example.demo.token.TokenUtil;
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
    private final ConcurrentHashMap<Integer, Set<WebSocketSession>> roomSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        roomSessions.compute(roomId(session), (room, sessions) -> {
            if (sessions == null) sessions = ConcurrentHashMap.newKeySet();
            sessions.add(session);
            return sessions;
        });
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        roomSessions.computeIfPresent(roomId(session), (room, sessions) -> {
            sessions.remove(session);
            return sessions.isEmpty() ? null : sessions;
        });
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage frame) throws IOException {
        long uid = userId(session);
        int roomId = roomId(session);
        if (!rooms.isMember(uid, roomId)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        Incoming incoming;
        try {
            incoming = json.readValue(frame.getPayload(), Incoming.class);
        } catch (JsonProcessingException e) {
            return;
        }
        if (incoming == null) {
            return;
        }

        Optional<Message> saved = messages.saveMessage(uid, roomId, incoming.msg(), incoming.fileUrl());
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
                    if (!rooms.isMember(userId(session), roomId)) {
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

    private static int roomId(WebSocketSession session) {
        return (int) session.getAttributes().get("roomId");
    }

    private static long userId(WebSocketSession session) {
        return (long) session.getAttributes().get(TokenUtil.USER_ID);
    }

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
