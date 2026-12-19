package com.wint.notification.application;

import com.wint.network.FollowGraph;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Both ends of live delivery. Sending broadcasts a {@link LiveMessage} to all instances;
 * receiving delivers it to whoever it concerns among this instance's connections. Followers are
 * resolved on the receiving side, bounded by who is connected there, not by the follower count.
 */
@Component
@RequiredArgsConstructor
public class LiveRelay implements LiveEvents {

  private final LiveBroadcast broadcast;
  private final LiveConnections connections;
  private final FollowGraph followGraph;
  private final JsonMapper json;

  @Override
  public void toUser(UUID userId, String event, Object payload) {
    broadcast.publish(new LiveMessage(userId, null, event, json.writeValueAsString(payload)));
  }

  @Override
  public void toFollowersOf(UUID authorId, String event, Object payload) {
    broadcast.publish(new LiveMessage(null, authorId, event, json.writeValueAsString(payload)));
  }

  public void receive(LiveMessage message) {
    if (message.userId() != null) {
      connections.deliver(message.userId(), message.event(), message.json());
    }
    if (message.followersOf() != null) {
      followGraph.followersAmong(message.followersOf(), connections.connectedUsers())
        .forEach(follower -> connections.deliver(follower, message.event(), message.json()));
    }
  }
}
