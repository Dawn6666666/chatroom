package com.example.demo.socket;

import com.example.demo.service.RoomService;
import com.example.demo.token.TokenUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class ChatHandshakeInterceptor implements HandshakeInterceptor {
    static final String CONNECTION = "chatConnection";

    private final TokenUtil tokens;
    private final RoomService rooms;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler handler, Map<String, Object> attributes) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            return false;
        }
        if (request.getHeaders().getOrigin() == null) {
            return reject(response, HttpStatus.FORBIDDEN);
        }

        HttpServletRequest http = servletRequest.getServletRequest();
        Long uid = tokens.getUserId(http);
        if (uid == null) {
            return reject(response, HttpStatus.UNAUTHORIZED);
        }

        // 直接读取 Spring 从连接地址中找到的房间 ID 和用户 ID。
        Map<?, ?> path = (Map<?, ?>) http.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        try {
            int roomId = Integer.parseInt((String) path.get("roomId"));
            String pathUserId = (String) path.get("userId");
            // 旧地址里的用户 ID 必须与 Cookie 中的身份一致。
            if ((pathUserId != null && Long.parseLong(pathUserId) != uid) || !rooms.isMember(uid, roomId)) {
                return reject(response, HttpStatus.FORBIDDEN);
            }
            // 把确认过的身份和房间留在连接上，接收消息时可以直接取用。
            attributes.put(CONNECTION, new ChatConnection(uid, roomId));
            return true;
        } catch (NumberFormatException e) {
            return reject(response, HttpStatus.BAD_REQUEST);
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler handler, Exception exception) {
    }

    private static boolean reject(ServerHttpResponse response, HttpStatus status) {
        response.setStatusCode(status);
        return false;
    }

    record ChatConnection(long userId, int roomId) {}
}
