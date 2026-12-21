package com.wint.moderation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class ModerationIntegrationTest extends IntegrationTest {

  /** Matches wint.moderation.auto-hide-after. */
  private static final int REPORTS_TO_HIDE = 10;
  private static final Duration WAIT = Duration.ofSeconds(10);

  @Test
  void aBlockHidesEachSideFromTheOtherAndEndsTheirFollows() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    follow(ada, grace).andExpect(status().isNoContent());
    follow(grace, ada).andExpect(status().isNoContent());
    String gracePost = publish(grace, "Grace's post");
    String adaPost = publish(ada, "Ada's post");

    as(ada, put("/api/v1/users/me/blocks/" + grace.id())).andExpect(status().isNoContent());

    assertThat(postIds(ada, "/api/v1/posts?limit=50")).contains(adaPost).doesNotContain(gracePost);
    assertThat(postIds(ada, "/api/v1/feed")).doesNotContain(gracePost);
    assertThat(postIds(grace, "/api/v1/posts?limit=50")).contains(gracePost).doesNotContain(adaPost);
    assertThat(postIds(ada, "/api/v1/users/" + grace.id() + "/posts")).isEmpty();
    as(ada, get("/api/v1/posts/" + gracePost)).andExpect(status().isNotFound());
    await().atMost(WAIT).until(() -> followers(ada) == 0 && followers(grace) == 0);

    follow(grace, ada).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("moderation.blocked"));
    as(grace, put("/api/v1/posts/" + adaPost + "/like")).andExpect(status().isForbidden());
    comment(grace, adaPost).andExpect(status().isForbidden());
    as(ada, get("/api/v1/users/me/blocks")).andExpect(jsonPath("$.items[0].username").value(grace.username()));
    as(grace, get("/api/v1/users/me/blocks")).andExpect(jsonPath("$.items").isEmpty());
    as(ada, get("/api/v1/users/me/blocks/" + grace.id())).andExpect(jsonPath("$.blocked").value(true));
    as(grace, get("/api/v1/users/me/blocks/" + ada.id())).andExpect(jsonPath("$.blocked").value(false));

    as(ada, delete("/api/v1/users/me/blocks/" + grace.id())).andExpect(status().isNoContent());
    assertThat(postIds(ada, "/api/v1/posts?limit=50")).contains(gracePost);
    follow(grace, ada).andExpect(status().isNoContent());
  }

  @Test
  void commentsOfBlockedUsersAreHiddenOnOtherPeoplesPosts() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    Session linus = users().signUp();
    String post = publish(linus, "Open thread");
    comment(grace, post).andExpect(status().isCreated());

    as(ada, put("/api/v1/users/me/blocks/" + grace.id()));

    as(ada, get("/api/v1/posts/" + post + "/comments")).andExpect(jsonPath("$.items").isEmpty());
    as(linus, get("/api/v1/posts/" + post + "/comments")).andExpect(jsonPath("$.items.length()").value(1));
  }

  @Test
  void reportsQueueUpForModeratorsAndRemovingDeletesTheContent() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    Session linus = users().signUp();
    Session moderator = moderator();
    String post = publish(grace, "Buy followers at a discount");

    report(ada, "/api/v1/posts/" + post, "SPAM").andExpect(status().isAccepted());
    report(ada, "/api/v1/posts/" + post, "SPAM").andExpect(status().isAccepted());
    report(linus, "/api/v1/posts/" + post, "SPAM").andExpect(status().isAccepted());
    report(grace, "/api/v1/posts/" + post, "SPAM").andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.code").value("report.own-content"));

    as(ada, get("/api/v1/admin/reports")).andExpect(status().isForbidden());
    String queue = as(moderator, get("/api/v1/admin/reports?limit=50")).andExpect(status().isOk())
      .andReturn().getResponse().getContentAsString();
    List<String> onPost = JsonPath.read(queue, "$.items[?(@.targetId == '" + post + "')].id");
    assertThat(onPost).hasSize(2);
    assertThat(JsonPath.<List<Object>>read(queue, "$.items[?(@.targetId == '" + post + "')].openReportsOnTarget"))
      .containsOnly(2);
    assertThat(JsonPath.<List<String>>read(queue, "$.items[?(@.targetId == '" + post + "')].snapshot"))
      .containsOnly("Buy followers at a discount");

    decide(moderator, onPost.getFirst(), "REMOVE").andExpect(status().isNoContent());

    await().atMost(WAIT).untilAsserted(() -> as(ada, get("/api/v1/posts/" + post)).andExpect(status().isNotFound()));
    String after = as(moderator, get("/api/v1/admin/reports?limit=50")).andReturn().getResponse().getContentAsString();
    assertThat(JsonPath.<List<String>>read(after, "$.items[*].targetId")).doesNotContain(post);
  }

  @Test
  void profilesAndCommentsCanBeReportedAndDismissed() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    Session moderator = moderator();
    String post = publish(ada, "Hello");
    String comment = JsonPath.read(comment(grace, post).andReturn().getResponse().getContentAsString(), "$.id");

    report(ada, "/api/v1/comments/" + comment, "HARASSMENT").andExpect(status().isAccepted());
    report(ada, "/api/v1/users/" + grace.id(), "OTHER").andExpect(status().isAccepted());

    String queue = as(moderator, get("/api/v1/admin/reports?limit=50")).andReturn().getResponse().getContentAsString();
    String userReport = JsonPath.<List<String>>read(queue, "$.items[?(@.targetId == '" + grace.id() + "')].id")
      .getFirst();
    assertThat(JsonPath.<List<String>>read(queue, "$.items[?(@.targetId == '" + grace.id() + "')].snapshot"))
      .containsOnly("Test " + grace.username() + " (@" + grace.username() + ")");
    decide(moderator, userReport, "REMOVE").andExpect(status().isUnprocessableContent());
    decide(moderator, userReport, "DISMISS").andExpect(status().isNoContent());

    String after = as(moderator, get("/api/v1/admin/reports?limit=50")).andReturn().getResponse().getContentAsString();
    assertThat(JsonPath.<List<String>>read(after, "$.items[*].targetId")).contains(comment)
      .doesNotContain(grace.id().toString());
  }

  @Test
  void aDecisionIsNotOverruledFromAnOutdatedQueue() throws Exception {
    Session ada = users().signUp();
    Session moderator = moderator();
    String post = publish(ada, "Worth keeping");
    report(users().signUp(), "/api/v1/posts/" + post, "SPAM").andExpect(status().isAccepted());
    String report = this.<String>inQueue(moderator, post, "id").getFirst();

    decide(moderator, report, "DISMISS").andExpect(status().isNoContent());
    decide(moderator, report, "SUSPEND").andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.code").value("report.already-decided"));

    as(ada, get("/api/v1/posts/" + post)).andExpect(status().isOk());
  }

  @Test
  void enoughReportsHideAPostUntilAModeratorDecides() throws Exception {
    Session grace = users().signUp();
    Session moderator = moderator();
    String post = publish(grace, "Polêmica");
    // Unconfirmed accounts may report, but do not count towards hiding.
    for (int i = 0; i < 2; i++) {
      report(users().signUpUnverified(), "/api/v1/posts/" + post, "SPAM").andExpect(status().isAccepted());
    }
    for (int i = 1; i < REPORTS_TO_HIDE; i++) {
      report(users().signUp(), "/api/v1/posts/" + post, "SPAM").andExpect(status().isAccepted());
    }
    assertThat(hiddenInQueue(moderator, post)).containsOnly(false);
    mvc.perform(get("/api/v1/posts/" + post)).andExpect(status().isOk());

    report(users().signUp(), "/api/v1/posts/" + post, "HATE").andExpect(status().isAccepted());

    await().atMost(WAIT).untilAsserted(() ->
      mvc.perform(get("/api/v1/posts/" + post)).andExpect(status().isNotFound()));
    assertThat(postIds(moderator, "/api/v1/posts?limit=50")).doesNotContain(post);
    as(moderator, put("/api/v1/posts/" + post + "/like")).andExpect(status().isNotFound());
    as(grace, get("/api/v1/posts/" + post)).andExpect(jsonPath("$.underReview").value(true));
    assertThat(hiddenInQueue(moderator, post)).containsOnly(true);

    decide(moderator, reportOn(moderator, post), "DISMISS").andExpect(status().isNoContent());

    await().atMost(WAIT).untilAsserted(() ->
      mvc.perform(get("/api/v1/posts/" + post)).andExpect(jsonPath("$.underReview").value(false)));
  }

  @Test
  void enoughReportsHideACommentFromEveryoneButItsAuthor() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    String post = publish(ada, "Conversa");
    String comment = JsonPath.read(comment(grace, post).andReturn().getResponse().getContentAsString(), "$.id");
    for (int i = 0; i < REPORTS_TO_HIDE; i++) {
      report(users().signUp(), "/api/v1/comments/" + comment, "HARASSMENT").andExpect(status().isAccepted());
    }

    await().atMost(WAIT).untilAsserted(() ->
      as(ada, get("/api/v1/posts/" + post + "/comments")).andExpect(jsonPath("$.items").isEmpty()));
    as(grace, get("/api/v1/posts/" + post + "/comments"))
      .andExpect(jsonPath("$.items[0].underReview").value(true));
  }

  private String reportOn(Session moderator, String targetId) throws Exception {
    return this.<String>inQueue(moderator, targetId, "id").getFirst();
  }

  private List<Boolean> hiddenInQueue(Session moderator, String targetId) throws Exception {
    return inQueue(moderator, targetId, "hidden");
  }

  private <T> List<T> inQueue(Session moderator, String targetId, String field) throws Exception {
    String queue = as(moderator, get("/api/v1/admin/reports?limit=50")).andReturn().getResponse().getContentAsString();
    return JsonPath.read(queue, "$.items[?(@.targetId == '" + targetId + "')]." + field);
  }

  private Session moderator() throws Exception {
    Session session = users().signUp();
    jdbc.update("update users set role = 'ADMIN' where id = ?", session.id());
    return users().login(session.email(), session.username());
  }

  private ResultActions as(Session session, MockHttpServletRequestBuilder request) throws Exception {
    return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, session.bearer()));
  }

  private ResultActions follow(Session follower, Session followee) throws Exception {
    return as(follower, put("/api/v1/users/me/following/" + followee.id()));
  }

  private String publish(Session author, String content) throws Exception {
    String json = as(author, post("/api/v1/posts").contentType(MediaType.APPLICATION_JSON)
      .content("{\"content\":\"%s\"}".formatted(content))).andExpect(status().isCreated())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(json, "$.id");
  }

  private ResultActions comment(Session author, String postId) throws Exception {
    return as(author, post("/api/v1/posts/" + postId + "/comments").contentType(MediaType.APPLICATION_JSON)
      .content("{\"content\":\"A comment\"}"));
  }

  private ResultActions report(Session reporter, String target, String reason) throws Exception {
    return as(reporter, post(target + "/report").contentType(MediaType.APPLICATION_JSON)
      .content("{\"reason\":\"%s\",\"details\":\"  \"}".formatted(reason)));
  }

  private ResultActions decide(Session moderator, String reportId, String verdict) throws Exception {
    return as(moderator, put("/api/v1/admin/reports/" + reportId).contentType(MediaType.APPLICATION_JSON)
      .content("{\"verdict\":\"%s\"}".formatted(verdict)));
  }

  private List<String> postIds(Session reader, String path) throws Exception {
    return JsonPath.read(as(reader, get(path)).andExpect(status().isOk()).andReturn().getResponse()
      .getContentAsString(), "$.items[*].id");
  }

  private int followers(Session user) throws Exception {
    return JsonPath.read(mvc.perform(get("/api/v1/users/" + user.id() + "/follow-stats")).andReturn()
      .getResponse().getContentAsString(), "$.followers");
  }
}
