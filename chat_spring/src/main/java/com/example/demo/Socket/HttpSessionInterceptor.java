package com.example.demo.Socket;

import com.example.demo.service.RoomService;
import com.example.demo.token.TokenUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
public class HttpSessionInterceptor implements HandshakeInterceptor {
    private final TokenUtil tokens;
    private final RoomService rooms;

    public HttpSessionInterceptor(TokenUtil tokens, RoomService rooms) {
        this.tokens = tokens;
        this.rooms = rooms;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler handler, Map<String, Object> attributes) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) return false;
        if (request.getHeaders().getOrigin() == null) {
            response.setStatusCode(HttpStatus.FORBIDDEN);
            return false;
        }

        Long uid = tokens.getUserId(servletRequest.getServletRequest());
        if (uid == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        String[] path = servletRequest.getServletRequest().getServletPath().split("/");
        try {
            int roomId = Integer.parseInt(path[2]);
            if ((path.length == 4 && Long.parseLong(path[3]) != uid) || !rooms.isMember(uid, roomId)) {
                response.setStatusCode(HttpStatus.FORBIDDEN);
                return false;
            }
            attributes.put("roomId", roomId);
            attributes.put(TokenUtil.USER_ID, uid);
            return true;
        } catch (NumberFormatException | IndexOutOfBoundsException e) {
            response.setStatusCode(HttpStatus.BAD_REQUEST);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler handler, Exception exception) {
    }
}
