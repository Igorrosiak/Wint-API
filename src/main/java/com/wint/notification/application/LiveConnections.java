package com.wint.notification.application;

import java.util.Set;
import java.util.UUID;

/** Port to the live connections of this instance; the web layer implements it with Server-Sent Events. */
public interface LiveConnections {

  void deliver(UUID userId, String event, String json);

  Set<UUID> connectedUsers();
}
