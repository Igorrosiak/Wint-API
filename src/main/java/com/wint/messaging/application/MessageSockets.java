package com.wint.messaging.application;

import java.util.Set;
import java.util.UUID;

/** Port to this instance's open message sockets; the web layer implements it with WebSockets. */
public interface MessageSockets {

  /** Sends a JSON frame to every socket the user has open here; nothing when they have none. */
  void send(UUID userId, String frame);

  Set<UUID> connectedUsers();
}
