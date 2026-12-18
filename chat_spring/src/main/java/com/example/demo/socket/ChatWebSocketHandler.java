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

/**
 * 管理在线连接、处理文本消息并按房间广播；底层协议处理交给 Spring。
 */
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {
    private static final Logger logger = LoggerFactory.getLogger(ChatWebSocketHandler.class);
    private final MessageService messages;
    private final RoomService rooms;
    private final ObjectMapper json;
    // 按群聊记录在线连接，同一个用户打开多个标签页会有多个连接。
    // 键是房间编号，值是在线连接集合；这里只保存当前进程的连接。
    // 多实例部署需要额外的跨实例消息分发机制。
    private final ConcurrentHashMap<Integer, Set<WebSocketSession>> roomSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        // 原子更新同一房间的集合，协调同时发生的连接加入与移除。
        roomSessions.compute(connection(session).roomId(), (room, sessions) -> {
            if (sessions == null) sessions = ConcurrentHashMap.newKeySet();
            sessions.add(session);
            return sessions;
        });
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        // 清理内存中的连接索引，不删除数据库中的群聊和历史消息。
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
        // 用户可能在握手后退出群聊，每次发送仍需检查当前权限。
        if (!rooms.isMember(connection.userId(), roomId)) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        Incoming incoming;
        try {
            // JSON 只提供正文与附件地址，发送者身份从可信连接上下文获取。
            incoming = json.readValue(frame.getPayload(), Incoming.class);
        } catch (JsonProcessingException e) {
            // 这一条消息的格式无法读取，连接仍可继续接收下一条消息。
            return;
        }
        if (incoming == null) {
            return;
        }

        // 业务层检查正文和附件归属，返回空结果时跳过本条消息。
        Optional<Message> saved = messages.saveMessage(connection.userId(), roomId, incoming.msg(), incoming.fileUrl());
        // 先保存历史，再把同一条消息发给群里的在线成员。
        // 先持久化便于历史恢复，但当前没有客户端确认或失败重传保证。
        if (saved.isPresent()) {
            broadcast(roomId, new TextMessage(json.writeValueAsString(Outgoing.from(saved.get()))));
        }
    }

    private void broadcast(int roomId, TextMessage message) {
        // 发送者自己也会收到广播；同账号的多个标签页对应多个连接。
        for (WebSocketSession session : roomSessions.getOrDefault(roomId, Set.of())) {
            try {
                // 同一个连接一次只发送一条消息，避免多人同时发言时互相打断。
                // 锁住单个连接以避免并发写入；不保证所有客户端的全局消息顺序。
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
                // 单个连接发送失败不阻止继续向其他在线连接发送。
                logger.debug("Could not deliver chat message to session " + session.getId(), e);
            }
        }
    }

    // 读取握手阶段写入的已验证身份，供连接生命周期中的各个回调使用。
    private static ChatConnection connection(WebSocketSession session) {
        return (ChatConnection) session.getAttributes().get(ChatHandshakeInterceptor.CONNECTION);
    }

    // 浏览器发来正文和可选的文件链接，发送者和文件详情由服务端补齐。
    private record Incoming(String msg, String fileUrl) {}
    private record Outgoing(long userId, String username, String avatar, String msg,
                            String fileUrl, String fileType, String fileName) {
        // 从持久化实体补齐用户资料和附件信息，避免采用客户端自报的数据。
        static Outgoing from(Message message) {
            User sender = message.getUser();
            FileData file = message.getFileData();
            return new Outgoing(sender.getUid(), sender.getUname(), sender.getAvatarUrl(), message.getMessageContent(),
                    file == null ? null : file.getFilePath(), file == null ? null : file.getFileType(),
                    file == null ? null : file.getFileName());
        }
    }
}
