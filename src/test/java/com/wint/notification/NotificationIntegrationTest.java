package com.wint.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

class NotificationIntegrationTest extends IntegrationTest {

  private static final Duration WAIT = Duration.ofSeconds(10);

  @Test
  void likesCommentsAndFollowsNotifyTheirTarget() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    String postId = publish(ada, "Notes on the Analytical Engine");

    like(grace, postId);
    comment(grace, postId, "Brilliant   work");
    follow(grace, ada);

    await().atMost(WAIT).until(() -> unread(ada) == 3);
    String inbox = inbox(ada);
    assertThat(JsonPath.<List<String>>read(inbox, "$.items[*].type"))
      .containsExactly("USER_FOLLOWED", "POST_COMMENTED", "POST_LIKED");
    assertThat(JsonPath.<List<String>>read(inbox, "$.items[*].actor.username")).containsOnly(grace.username());
    assertThat(JsonPath.<String>read(inbox, "$.items[1].excerpt")).isEqualTo("Brilliant work");
    assertThat(JsonPath.<String>read(inbox, "$.items[2].excerpt")).isEqualTo("Notes on the Analytical Engine");
    assertThat(JsonPath.<String>read(inbox, "$.items[2].postId")).isEqualTo(postId);
    assertThat(JsonPath.<Object>read(inbox, "$.items[0].postId")).isNull();
  }

  @Test
  void likingAgainDoesNotNotifyTwiceAndOwnActionsNeverNotify() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    String postId = publish(ada, "Hello");

    like(ada, postId);
    like(grace, postId);
    mvc.perform(delete("/api/v1/posts/" + postId + "/like").header("Authorization", grace.bearer()));
    like(grace, postId);
    follow(grace, ada);

    await().atMost(WAIT).until(() -> unread(ada) >= 2);
    assertThat(JsonPath.<List<String>>read(inbox(ada), "$.items[*].type"))
      .containsExactly("USER_FOLLOWED", "POST_LIKED");
  }

  @Test
  void markingAllReadClearsTheBadge() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    follow(grace, ada);
    await().atMost(WAIT).until(() -> unread(ada) == 1);

    mvc.perform(put("/api/v1/notifications/read").header("Authorization", ada.bearer()))
      .andExpect(status().isNoContent());

    assertThat(unread(ada)).isZero();
    mvc.perform(get("/api/v1/notifications").header("Authorization", ada.bearer()))
      .andExpect(jsonPath("$.items[0].read").value(true));
  }

  @Test
  void connectedUsersReceiveNotificationsAndTheirFolloweesPostsLive() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    follow(ada, grace);
    MockHttpServletResponse stream = mvc.perform(get("/api/v1/stream").header("Authorization", ada.bearer())
        .accept(MediaType.TEXT_EVENT_STREAM))
      .andExpect(request().asyncStarted())
      .andReturn().getResponse();

    String postId = publish(grace, "Fresh from Grace");
    follow(grace, ada);

    await().atMost(WAIT).untilAsserted(() -> assertThat(stream.getContentAsString())
      .contains("event:ready")
      .contains("event:post", postId)
      .contains("event:notification", "USER_FOLLOWED", "\"unreadCount\":1"));
  }

  @Test
  void theBadgeCountsNotificationsThatArriveTogether() throws Exception {
    Session ada = users().signUp();
    List<Session> followers = List.of(
      users().signUp(), users().signUp(), users().signUp(), users().signUp(), users().signUp());
    MockHttpServletResponse stream = mvc.perform(get("/api/v1/stream").header("Authorization", ada.bearer())
        .accept(MediaType.TEXT_EVENT_STREAM))
      .andExpect(request().asyncStarted())
      .andReturn().getResponse();

    try (var together = Executors.newFixedThreadPool(followers.size())) {
      for (Session follower : followers) {
        together.submit(() -> {
          follow(follower, ada);
          return null;
        });
      }
    }

    await().atMost(WAIT).untilAsserted(() -> assertThat(Pattern.compile("\"unreadCount\":(\\d+)")
      .matcher(stream.getContentAsString()).results().map(count -> count.group(1)))
      .containsExactly("1", "2", "3", "4", "5"));
  }

  @Test
  void notificationsAndTheStreamRequireSignIn() throws Exception {
    mvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
    mvc.perform(get("/api/v1/stream")).andExpect(status().isUnauthorized());
  }

  private String publish(Session author, String content) throws Exception {
    String body = mvc.perform(post("/api/v1/posts").header("Authorization", author.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"" + content + "\"}"))
      .andExpect(status().isCreated())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private void like(Session user, String postId) throws Exception {
    mvc.perform(put("/api/v1/posts/" + postId + "/like").header("Authorization", user.bearer()))
      .andExpect(status().isOk());
  }

  private void comment(Session user, String postId, String content) throws Exception {
    mvc.perform(post("/api/v1/posts/" + postId + "/comments").header("Authorization", user.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"" + content + "\"}"))
      .andExpect(status().isCreated());
  }

  private void follow(Session follower, Session followee) throws Exception {
    mvc.perform(put("/api/v1/users/me/following/" + followee.id()).header("Authorization", follower.bearer()))
      .andExpect(status().isNoContent());
  }

  private long unread(Session user) throws Exception {
    String body = mvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", user.bearer()))
      .andReturn().getResponse().getContentAsString();
    return ((Number) JsonPath.read(body, "$.count")).longValue();
  }

  private String inbox(Session user) throws Exception {
    return mvc.perform(get("/api/v1/notifications").header("Authorization", user.bearer()))
      .andExpect(status().isOk())
      .andReturn().getResponse().getContentAsString();
  }
}
