package com.wint.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.wint.network.FollowGraph;
import com.wint.notification.application.LiveConnections;
import com.wint.notification.application.LiveMessage;
import com.wint.notification.application.LiveRelay;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class LiveRelayTest {

  private final UUID author = UUID.randomUUID();
  private final UUID onlineFollower = UUID.randomUUID();
  private final UUID offlineFollower = UUID.randomUUID();
  private final UUID onlineStranger = UUID.randomUUID();

  private final List<LiveMessage> broadcast = new ArrayList<>();
  private final List<String> delivered = new ArrayList<>();

  private final LiveConnections connections = new LiveConnections() {
    @Override
    public void deliver(UUID userId, String event, String json) {
      delivered.add(userId + " " + event + " " + json);
    }

    @Override
    public Set<UUID> connectedUsers() {
      return Set.of(onlineFollower, onlineStranger);
    }
  };

  private final FollowGraph followGraph = new FollowGraph() {
    @Override
    public List<UUID> followingIds(UUID userId) {
      return List.of();
    }

    @Override
    public Set<UUID> followersAmong(UUID userId, Collection<UUID> candidates) {
      Set<UUID> followers = new HashSet<>(Set.of(onlineFollower, offlineFollower));
      followers.retainAll(candidates);
      return followers;
    }
  };

  private final LiveRelay relay = new LiveRelay(broadcast::add, connections, followGraph, JsonMapper.builder().build());

  @Test
  void eventsForFollowersReachOnlyTheFollowersConnectedHere() {
    relay.toFollowersOf(author, "post", new Payload("p1"));
    relay.receive(broadcast.getFirst());

    assertThat(delivered).containsExactly(onlineFollower + " post {\"id\":\"p1\"}");
  }

  @Test
  void eventsForAUserReachThatUser() {
    relay.toUser(onlineStranger, "read", new Payload("x"));
    relay.receive(broadcast.getFirst());

    assertThat(delivered).containsExactly(onlineStranger + " read {\"id\":\"x\"}");
  }

  record Payload(String id) {
  }
}
