package com.wint.network;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

class NetworkIntegrationTest extends IntegrationTest {

  @Test
  void followingIsIdempotentAndShowsInTheStats() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();

    follow(ada, grace.id()).andExpect(status().isNoContent());
    follow(ada, grace.id()).andExpect(status().isNoContent());

    mvc.perform(get("/api/v1/users/" + grace.id() + "/follow-stats").header("Authorization", ada.bearer()))
      .andExpect(jsonPath("$.followers").value(1))
      .andExpect(jsonPath("$.following").value(0))
      .andExpect(jsonPath("$.followedByMe").value(true));
    mvc.perform(get("/api/v1/users/" + grace.id() + "/follow-stats"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.followedByMe").value(false));
  }

  @Test
  void followingTwiceAtTheSameTimeIsNotAnError() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    List<Callable<Integer>> clicks = Collections.nCopies(8,
      () -> follow(ada, grace.id()).andReturn().getResponse().getStatus());

    try (var together = Executors.newFixedThreadPool(clicks.size())) {
      for (var answer : together.invokeAll(clicks)) {
        assertThat(answer.get()).isEqualTo(204);
      }
    }
  }

  @Test
  void unfollowingIsIdempotent() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    follow(ada, grace.id());

    for (int attempt = 0; attempt < 2; attempt++) {
      mvc.perform(delete("/api/v1/users/me/following/" + grace.id()).header("Authorization", ada.bearer()))
        .andExpect(status().isNoContent());
    }
    mvc.perform(get("/api/v1/users/" + grace.id() + "/follow-stats"))
      .andExpect(jsonPath("$.followers").value(0));
  }

  @Test
  void usersCannotFollowThemselvesOrUnknownUsers() throws Exception {
    Session ada = users().signUp();

    follow(ada, ada.id()).andExpect(status().isUnprocessableContent());
    follow(ada, UUID.randomUUID()).andExpect(status().isNotFound());
  }

  @Test
  void followersArePaginatedNewestFirst() throws Exception {
    Session star = users().signUp();
    Session first = users().signUp();
    Session second = users().signUp();
    Session third = users().signUp();
    for (Session fan : new Session[] {first, second, third}) {
      follow(fan, star.id());
    }

    String page1 = mvc.perform(get("/api/v1/users/" + star.id() + "/followers?limit=2"))
      .andExpect(jsonPath("$.items[*].username").value(contains(third.username(), second.username())))
      .andExpect(jsonPath("$.nextCursor").isString())
      .andReturn().getResponse().getContentAsString();

    mvc.perform(get("/api/v1/users/" + star.id() + "/followers?limit=2&cursor=" + JsonPath.read(page1, "$.nextCursor")))
      .andExpect(jsonPath("$.items[*].username").value(contains(first.username())))
      .andExpect(jsonPath("$.nextCursor").doesNotExist());
  }

  @Test
  void aForgedCursorIsABadRequest() throws Exception {
    Session ada = users().signUp();

    mvc.perform(get("/api/v1/users/" + ada.id() + "/following?cursor=not-a-cursor"))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.type").value("https://wint.dev/problems/invalid-cursor"));
  }

  @Test
  void suggestionsPreferFriendsOfFriendsAndSkipWhoYouFollow() throws Exception {
    Session me = users().signUp();
    Session friend = users().signUp();
    Session friendOfFriend = users().signUp();
    follow(me, friend.id());
    follow(friend, friendOfFriend.id());

    String body = mvc.perform(get("/api/v1/users/me/suggestions?limit=20").header("Authorization", me.bearer()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[0].username").value(friendOfFriend.username()))
      .andExpect(jsonPath("$[*].username").value(not(hasItem(friend.username()))))
      .andExpect(jsonPath("$[*].username").value(not(hasItem(me.username()))))
      .andReturn().getResponse().getContentAsString();
    assertThat(JsonPath.<List<String>>read(body, "$[*].id")).doesNotHaveDuplicates();
  }

  private ResultActions follow(Session follower, UUID followeeId) throws Exception {
    return mvc.perform(put("/api/v1/users/me/following/" + followeeId).header("Authorization", follower.bearer()));
  }
}
