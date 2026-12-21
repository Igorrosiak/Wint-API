package com.wint.shared.pubsub;

import java.util.function.Consumer;

/**
 * Messages to every API instance, this one included: how a live event reaches a user connected to
 * another instance. Delivery is at most once. A message sent inside a transaction goes out only if
 * and when it commits. Messages sent while an instance is reconnecting are lost to it, so payloads
 * must be things a client can recover from by reloading.
 */
public interface PubSub {

  /** At most {@link #MAX_PAYLOAD_BYTES}: send ids and let receivers load the rest, not whole documents. */
  int MAX_PAYLOAD_BYTES = 7_900;

  void publish(String channel, String payload);

  /**
   * Calls {@code handler} with each payload published on {@code channel}, in order, on a thread of
   * the channel's own. A failing handler loses that message only. Subscribe during startup.
   */
  void subscribe(String channel, Consumer<String> handler);
}
