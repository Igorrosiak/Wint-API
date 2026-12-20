package com.wint.messaging.web;

import com.wint.shared.security.SecurityProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
class MessageSocketConfig implements WebSocketConfigurer {

  static final String PATH = "/api/v1/ws";

  private final MessageSocketHandler handler;
  private final SecurityProperties security;

  /** Only the app's own origins may open a socket (no cross-site WebSocket hijacking). */
  @Override
  public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    registry.addHandler(handler, PATH).setAllowedOrigins(security.allowedOrigins().toArray(String[]::new));
  }
}
