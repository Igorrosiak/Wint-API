package com.wint.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class PostIntegrationTest extends IntegrationTest {

  @Test
  void publishedPostIsReadableByAnyone() throws Exception {
    Session ada = users().signUp();
    String id = publish(ada, "  Hello, Wint!  ");

    mvc.perform(get("/api/v1/posts/" + id))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.content").value("Hello, Wint!"))
      .andExpect(jsonPath("$.author.username").value(ada.username()))
      .andExpect(jsonPath("$.likeCount").value(0))
      .andExpect(jsonPath("$.likedByMe").value(false))
      .andExpect(jsonPath("$.editedAt").doesNotExist());
  }

  @Test
  void invalidContentIsRejected() throws Exception {
    Session ada = users().signUp();

    for (String content : new String[] {"   ", "x".repeat(3001)}) {
      mvc.perform(post("/api/v1/posts").header("Authorization", ada.bearer())
          .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"" + content + "\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors.content").exists());
    }
  }

  @Test
  void onlyTheAuthorEditsOrDeletes() throws Exception {
    Session ada = users().signUp();
    Session mallory = users().signUp();
    String id = publish(ada, "Original");

    mvc.perform(put("/api/v1/posts/" + id).header("Authorization", mallory.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Hacked\"}"))
      .andExpect(status().isForbidden());
    mvc.perform(delete("/api/v1/posts/" + id).header("Authorization", mallory.bearer()))
      .andExpect(status().isForbidden());

    mvc.perform(put("/api/v1/posts/" + id).header("Authorization", ada.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Edited\"}"))
      .andExpect(jsonPath("$.content").value("Edited"))
      .andExpect(jsonPath("$.editedAt").isString());
    mvc.perform(delete("/api/v1/posts/" + id).header("Authorization", ada.bearer()))
      .andExpect(status().isNoContent());
    mvc.perform(get("/api/v1/posts/" + id)).andExpect(status().isNotFound());
  }

  @Test
  void feedShowsOwnAndFollowedPostsNewestFirst() throws Exception {
    Session me = users().signUp();
    Session followed = users().signUp();
    Session stranger = users().signUp();
    follow(me, followed);
    String mine = publish(me, "mine");
    String theirs = publish(followed, "theirs");
    String hidden = publish(stranger, "hidden");

    mvc.perform(get("/api/v1/feed").header("Authorization", me.bearer()))
      .andExpect(jsonPath("$.items[*].id").value(contains(theirs, mine)))
      .andExpect(jsonPath("$.items[*].id").value(not(hasItem(hidden))));
  }

  @Test
  void feedPagesNeverRepeatOrSkipPosts() throws Exception {
    Session me = users().signUp();
    String[] ids = new String[5];
    for (int i = 0; i < ids.length; i++) {
      ids[i] = publish(me, "post " + i);
    }

    String page1 = feedPage(me, null);
    String cursor1 = JsonPath.read(page1, "$.nextCursor");
    String page2 = feedPage(me, cursor1);
    String page3 = feedPage(me, JsonPath.read(page2, "$.nextCursor"));

    assertThat(JsonPath.<List<String>>read(page1, "$.items[*].id"))
      .containsExactly(ids[4], ids[3]);
    assertThat(JsonPath.<List<String>>read(page2, "$.items[*].id"))
      .containsExactly(ids[2], ids[1]);
    assertThat(JsonPath.<List<String>>read(page3, "$.items[*].id"))
      .containsExactly(ids[0]);
    assertThat((Object) JsonPath.read(page3, "$.nextCursor")).isNull();
  }

  @Test
  void likingIsIdempotentAndPersonalized() throws Exception {
    Session author = users().signUp();
    Session fan = users().signUp();
    String id = publish(author, "Like me");

    for (int attempt = 0; attempt < 2; attempt++) {
      mvc.perform(put("/api/v1/posts/" + id + "/like").header("Authorization", fan.bearer()))
        .andExpect(jsonPath("$.likeCount").value(1))
        .andExpect(jsonPath("$.likedByMe").value(true));
    }
    mvc.perform(get("/api/v1/posts/" + id).header("Authorization", fan.bearer()))
      .andExpect(jsonPath("$.likedByMe").value(true));
    mvc.perform(get("/api/v1/posts/" + id).header("Authorization", author.bearer()))
      .andExpect(jsonPath("$.likedByMe").value(false));

    mvc.perform(delete("/api/v1/posts/" + id + "/like").header("Authorization", fan.bearer()))
      .andExpect(jsonPath("$.likeCount").value(0))
      .andExpect(jsonPath("$.likedByMe").value(false));
    mvc.perform(put("/api/v1/posts/" + UUID.randomUUID() + "/like").header("Authorization", fan.bearer()))
      .andExpect(status().isNotFound());
  }

  @Test
  void commentsAreCountedAndModeratedByThePostAuthor() throws Exception {
    Session author = users().signUp();
    Session commenter = users().signUp();
    Session stranger = users().signUp();
    String postId = publish(author, "Discuss");
    String commentId = comment(commenter, postId, "First!");
    comment(commenter, postId, "Second");

    mvc.perform(get("/api/v1/posts/" + postId + "/comments"))
      .andExpect(jsonPath("$.items[*].content").value(contains("Second", "First!")))
      .andExpect(jsonPath("$.items[0].author.username").value(commenter.username()));
    mvc.perform(get("/api/v1/posts/" + postId)).andExpect(jsonPath("$.commentCount").value(2));

    mvc.perform(delete("/api/v1/comments/" + commentId).header("Authorization", stranger.bearer()))
      .andExpect(status().isForbidden());
    mvc.perform(delete("/api/v1/comments/" + commentId).header("Authorization", author.bearer()))
      .andExpect(status().isNoContent());
    mvc.perform(get("/api/v1/posts/" + postId)).andExpect(jsonPath("$.commentCount").value(1));
  }

  @Test
  void deletingAPostRemovesItsLikesAndComments() throws Exception {
    Session author = users().signUp();
    Session fan = users().signUp();
    String id = publish(author, "Short-lived");
    mvc.perform(put("/api/v1/posts/" + id + "/like").header("Authorization", fan.bearer()));
    comment(fan, id, "Nice");

    mvc.perform(delete("/api/v1/posts/" + id).header("Authorization", author.bearer()))
      .andExpect(status().isNoContent());
    mvc.perform(get("/api/v1/posts/" + id + "/comments")).andExpect(status().isNotFound());
  }

  /** Counters are kept by triggers, so cascades from a deleted account keep them right. */
  @Test
  void deletingAnAccountUpdatesTheCountersOnOtherPeoplesPosts() throws Exception {
    Session author = users().signUp();
    Session leaving = users().signUp();
    String id = publish(author, "Popular");
    mvc.perform(put("/api/v1/posts/" + id + "/like").header("Authorization", leaving.bearer()));
    comment(leaving, id, "Bye");

    // The like and the comment are still becoming notifications, which lock the same rows in another
    // order. The deletion job retries after such a deadlock; a plain delete has to wait for them.
    await().until(() -> jdbc.queryForObject(
      "select count(*) from event_publication where serialized_event like ?", Integer.class,
      "%" + leaving.id() + "%") == 0);
    jdbc.update("delete from users where id = ?", leaving.id());

    mvc.perform(get("/api/v1/posts/" + id))
      .andExpect(jsonPath("$.likeCount").value(0))
      .andExpect(jsonPath("$.commentCount").value(0));
  }

  @Test
  void profilesAndExploreListPostsWithoutSigningIn() throws Exception {
    Session ada = users().signUp();
    String id = publish(ada, "Public");

    mvc.perform(get("/api/v1/users/" + ada.id() + "/posts"))
      .andExpect(jsonPath("$.items[*].id").value(contains(id)));
    mvc.perform(get("/api/v1/posts?limit=50"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.items[*].id").value(hasItem(id)));
    mvc.perform(get("/api/v1/feed")).andExpect(status().isUnauthorized());
  }

  private String publish(Session author, String content) throws Exception {
    String body = mvc.perform(post("/api/v1/posts").header("Authorization", author.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"" + content + "\"}"))
      .andExpect(status().isCreated())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private String comment(Session author, String postId, String content) throws Exception {
    String body = mvc.perform(post("/api/v1/posts/" + postId + "/comments").header("Authorization", author.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"" + content + "\"}"))
      .andExpect(status().isCreated())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(body, "$.id");
  }

  private void follow(Session follower, Session followee) throws Exception {
    mvc.perform(put("/api/v1/users/me/following/" + followee.id()).header("Authorization", follower.bearer()))
      .andExpect(status().isNoContent());
  }

  private String feedPage(Session reader, String cursor) throws Exception {
    String url = "/api/v1/feed?limit=2" + (cursor == null ? "" : "&cursor=" + cursor);
    return mvc.perform(get(url).header("Authorization", reader.bearer()))
      .andExpect(status().isOk())
      .andReturn().getResponse().getContentAsString();
  }
}
