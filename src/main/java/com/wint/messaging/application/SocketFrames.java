package com.wint.messaging.application;

import java.util.UUID;

/** What the server sends over a message socket. Every frame has a {@code type}. */
public final class SocketFrames {

  private SocketFrames() {
  }

  public record Ready(String type) {
    public static Ready now() {
      return new Ready("ready");
    }
  }

  public record NewMessage(String type, MessageView message) {
    static NewMessage of(MessageView message) {
      return new NewMessage("message", message);
    }
  }

  public record Typing(String type, UUID conversationId, UUID userId) {
    static Typing of(UUID conversationId, UUID userId) {
      return new Typing("typing", conversationId, userId);
    }
  }

  public record Read(String type, UUID conversationId, UUID userId, UUID messageId) {
    static Read of(UUID conversationId, UUID userId, UUID messageId) {
      return new Read("read", conversationId, userId, messageId);
    }
  }

  /** {@code code} is one of the API's error codes, e.g. {@code socket.unauthenticated}. */
  public record Failure(String type, String code) {
    public static Failure of(String code) {
      return new Failure("error", code);
    }
  }
}
