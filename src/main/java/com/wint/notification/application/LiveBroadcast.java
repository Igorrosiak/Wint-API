package com.wint.notification.application;

/** Port to the channel that carries live messages to every API instance, this one included. */
public interface LiveBroadcast {

  void publish(LiveMessage message);
}
