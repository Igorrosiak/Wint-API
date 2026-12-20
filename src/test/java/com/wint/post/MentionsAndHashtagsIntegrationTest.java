package com.wint.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class MentionsAndHashtagsIntegrationTest extends IntegrationTest {

  private static final Duration WAIT = Duration.ofSeconds(10);

  @Test
  void mentionsInPostsAndCommentsNotifyOncePerPlace() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    String postId = publish(ada, "Reviewing with @" + grace.username().toUpperCase() + " and @nobody_here_123");
    edit(ada, postId, "Reviewed with @" + grace.username() + ", thanks!");
    String commentId = comment(ada, postId, "@" + grace.username() + " one more thing");
    comment(ada, postId, "Talking to myself, @" + ada.username());

    await().atMost(WAIT).until(() -> unread(grace) == 2);
    String inbox = inbox(grace);
    assertThat(JsonPath.<List<String>>read(inbox, "$.items[*].type")).containsOnly("MENTIONED");
    assertThat(JsonPath.<String>read(inbox, "$.items[0].commentId")).isEqualTo(commentId);
    assertThat(JsonPath.<String>read(inbox, "$.items[0].postId")).isEqualTo(postId);
    assertThat(JsonPath.<Object>read(inbox, "$.items[1].commentId")).isNull();
    assertThat(JsonPath.<String>read(inbox, "$.items[1].excerpt")).startsWith("Reviewing with @");
    assertThat(unread(ada)).isZero();
  }

  @Test
  void aBlockedPersonsMentionsDoNotNotify() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    mvc.perform(put("/api/v1/users/me/blocks/" + ada.id()).header("Authorization", grace.bearer()))
      .andExpect(status().isNoContent());
    publish(ada, "Hey @" + grace.username());
    Session alan = users().signUp();
    publish(alan, "Hey @" + grace.username());

    await().atMost(WAIT).until(() -> unread(grace) == 1);
    assertThat(JsonPath.<List<String>>read(inbox(grace), "$.items[*].actor.username"))
      .containsExactly(alan.username());
  }

  @Test
  void aTagListsItsPostsWhateverTheCase() throws Exception {
    String tag = "tag" + UUID.randomUUID().toString().substring(0, 8);
    Session ada = users().signUp();
    String first = publish(ada, "Learning #" + tag.toUpperCase());
    String second = publish(ada, "More #" + tag + " today");
    String edited = publish(ada, "Will be untagged #" + tag);
    edit(ada, edited, "No tag any more");

    // A "#" typed by the reader arrives percent-encoded.
    mvc.perform(get(URI.create("/api/v1/hashtags/%23" + tag.toUpperCase() + "/posts")))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.items[*].id").value(contains(second, first)));
    mvc.perform(get("/api/v1/hashtags/{tag}/posts", "not a tag")).andExpect(jsonPath("$.items").isEmpty());
  }

  @Test
  void trendingRanksTagsByPeopleBeforePosts() throws Exception {
    String spam = "spam" + UUID.randomUUID().toString().substring(0, 8);
    String popular = "pop" + UUID.randomUUID().toString().substring(0, 8);
    Session spammer = users().signUp();
    for (int i = 0; i < 4; i++) {
      publish(spammer, "#" + spam + " " + i);
    }
    for (int i = 0; i < 2; i++) {
      publish(users().signUp(), "#" + popular);
    }

    String trending = mvc.perform(get("/api/v1/hashtags/trending"))
      .andExpect(status().isOk())
      .andReturn().getResponse().getContentAsString();
    List<String> tags = JsonPath.read(trending, "$[*].tag");
    assertThat(tags).contains(popular, spam);
    assertThat(tags.indexOf(popular)).isLessThan(tags.indexOf(spam));
    assertThat(JsonPath.<List<Integer>>read(trending, "$[?(@.tag == '" + spam + "')].posts")).containsExactly(4);
  }

  private String publish(Session author, String content) throws Exception {
    String body = mvc.perform(post("/api/v1/posts").header("Authorization", author.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(json(content)))
      .andExpect(status().isCreated())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private void edit(Session author, String postId, String content) throws Exception {
    mvc.perform(put("/api/v1/posts/" + postId).header("Authorization", author.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(json(content)))
      .andExpect(status().isOk());
  }

  private String comment(Session author, String postId, String content) throws Exception {
    String body = mvc.perform(post("/api/v1/posts/" + postId + "/comments").header("Authorization", author.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(json(content)))
      .andExpect(status().isCreated())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private int unread(Session user) throws Exception {
    String body = mvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", user.bearer()))
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.count");
  }

  private String inbox(Session user) throws Exception {
    return mvc.perform(get("/api/v1/notifications").header("Authorization", user.bearer()))
      .andReturn().getResponse().getContentAsString();
  }

  private static String json(String content) {
    return "{\"content\":\"" + content + "\"}";
  }
}
