package com.example.demo.socket;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * 注册 WebSocket 路径，并绑定握手鉴权与聊天消息处理器。
 * 浏览器请求中的 /api 前缀由代理移除，此处使用后端实际路径。
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {
    private final ChatWebSocketHandler handler;
    private final ChatHandshakeInterceptor auth;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 前端用房间 ID 连接，旧版地址末尾还带用户 ID。两种地址走同一个聊天处理器。
        // 保留 Spring 默认同源限制；拦截器在升级前校验，处理器负责连接后的通信。
        registry.addHandler(handler, "/chat/{roomId}", "/chat/{roomId}/{userId}")
                .addInterceptors(auth);
    }
}
