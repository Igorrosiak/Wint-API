package com.wint.user;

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
import com.wint.support.TestUsers;
import com.wint.support.TestUsers.Session;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Deactivating, deleting and suspending accounts, and what everyone else sees meanwhile (ADR-0016). */
class AccountStatusIntegrationTest extends IntegrationTest {

  private static final String CONFIRMED = "{\"password\":\"" + TestUsers.PASSWORD + "\"}";

  @Test
  void aDeactivatedAccountDisappearsEverywhereAndComesBackOnSignIn() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    String adaPost = publish(ada, "Já volto");
    String gracePost = publish(grace, "Fico por aqui");
    send(ada, post("/api/v1/posts/" + gracePost + "/comments"), "{\"content\":\"Boa!\"}")
      .andExpect(status().isCreated());
    send(ada, post("/api/v1/conversations"), message(grace)).andExpect(status().isCreated());

    send(ada, post("/api/v1/users/me/deactivation"), CONFIRMED).andExpect(status().isNoContent());

    mvc.perform(get("/api/v1/users/" + ada.username())).andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/users/" + ada.id() + "/skills")).andExpect(status().isNotFound());
    mvc.perform(get("/u/" + ada.username())).andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/users?q=" + ada.username())).andExpect(jsonPath("$.content").isEmpty());
    mvc.perform(get("/api/v1/posts/" + adaPost)).andExpect(status().isNotFound());
    assertThat(ids(grace, "/api/v1/posts?limit=50")).contains(gracePost).doesNotContain(adaPost);
    as(grace, get("/api/v1/posts/" + gracePost + "/comments")).andExpect(jsonPath("$.items").isEmpty());
    as(grace, get("/api/v1/conversations")).andExpect(jsonPath("$.items").isEmpty());
    as(grace, get("/api/v1/conversations/unread-count")).andExpect(jsonPath("$.count").value(0));
    send(grace, post("/api/v1/conversations"), message(ada)).andExpect(status().isNotFound());
    as(grace, put("/api/v1/users/me/following/" + ada.id())).andExpect(status().isNotFound());
    as(grace, put("/api/v1/posts/" + adaPost + "/like")).andExpect(status().isNotFound());

    // The access token outlives the session: it may still read, never write.
    send(ada, post("/api/v1/posts"), "{\"content\":\"?\"}").andExpect(status().isUnauthorized());
    mvc.perform(post("/api/v1/auth/refresh").with(ada.cookieAuth())).andExpect(status().isUnauthorized());

    users().login(ada.email(), ada.username());

    mvc.perform(get("/api/v1/users/" + ada.username())).andExpect(status().isOk());
    assertThat(ids(grace, "/api/v1/posts?limit=50")).contains(adaPost);
    as(grace, get("/api/v1/conversations/unread-count")).andExpect(jsonPath("$.count").value(1));
  }

  @Test
  void deletingTheAccountIsPermanent() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    String adaPost = publish(ada, "Adeus");
    send(ada, post("/api/v1/conversations"), message(grace)).andExpect(status().isCreated());

    send(ada, post("/api/v1/users/me/deletion"), CONFIRMED).andExpect(status().isNoContent());

    assertThat(jdbc.queryForObject("select count(*) from users where id = ?", Integer.class, ada.id())).isZero();
    assertThat(jdbc.queryForObject("select count(*) from messages where sender_id = ?", Integer.class, ada.id()))
      .isZero();
    mvc.perform(get("/api/v1/posts/" + adaPost)).andExpect(status().isNotFound());
    login(ada).andExpect(status().isUnauthorized());
    send(ada, post("/api/v1/posts"), "{\"content\":\"?\"}").andExpect(status().isUnauthorized());
  }

  @Test
  void closingAnAccountAsksForThePassword() throws Exception {
    Session ada = users().signUp();
    for (String action : List.of("deactivation", "deletion")) {
      send(ada, post("/api/v1/users/me/" + action), "{\"password\":\"wrong\"}")
        .andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("user.password-incorrect"));
      send(ada, post("/api/v1/users/me/" + action), "{}").andExpect(status().isBadRequest());
      mvc.perform(post("/api/v1/users/me/" + action).contentType(MediaType.APPLICATION_JSON).content(CONFIRMED))
        .andExpect(status().isUnauthorized());
    }
    mvc.perform(get("/api/v1/users/" + ada.username())).andExpect(status().isOk());
  }

  @Test
  void aModeratorSuspendsTheAccountBehindAReport() throws Exception {
    Session spammer = users().signUp();
    Session moderator = moderator();
    String spam = publish(spammer, "Ganhe dinheiro fácil");
    String kept = publish(spammer, "Bom dia");
    String report = reportAndFind(moderator, "/api/v1/posts/" + spam, spam);

    decide(moderator, report, "{\"verdict\":\"SUSPEND\",\"suspensionDays\":7}").andExpect(status().isNoContent());

    login(spammer).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("account.suspended"))
      .andExpect(jsonPath("$.suspendedUntil").isNotEmpty());
    wrongPassword(spammer).andExpect(status().isUnauthorized());
    send(spammer, post("/api/v1/posts"), "{\"content\":\"de novo\"}").andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/users/" + spammer.username())).andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/posts/" + kept)).andExpect(status().isNotFound());
    assertThat(suspendedNames(moderator)).contains(spammer.username());

    as(users().signUp(), delete("/api/v1/admin/suspensions/" + spammer.id())).andExpect(status().isForbidden());
    as(moderator, delete("/api/v1/admin/suspensions/" + spammer.id())).andExpect(status().isNoContent());

    login(spammer).andExpect(status().isOk());
    mvc.perform(get("/api/v1/posts/" + kept)).andExpect(status().isOk());
    // The verdict upheld the report: that post is gone for good.
    await().atMost(Duration.ofSeconds(10)).until(() ->
      jdbc.queryForObject("select count(*) from posts where id = ?", Integer.class, UUID.fromString(spam)) == 0);
    assertThat(suspendedNames(moderator)).doesNotContain(spammer.username());
  }

  @Test
  void aSuspensionEndsByItselfAndOneWithoutEndDoesNot() throws Exception {
    Session ada = users().signUp();
    Session moderator = moderator();
    String report = reportAndFind(moderator, "/api/v1/users/" + ada.id(), ada.id().toString());
    decide(moderator, report, "{\"verdict\":\"SUSPEND\"}").andExpect(status().isNoContent());
    login(ada).andExpect(status().isForbidden()).andExpect(jsonPath("$.suspendedUntil").doesNotExist());

    jdbc.update("update users set suspended_until = now() - interval '1 second' where id = ?", ada.id());

    mvc.perform(get("/api/v1/users/" + ada.username())).andExpect(status().isOk());
    mvc.perform(get("/api/v1/users?q=" + ada.username())).andExpect(jsonPath("$.content.length()").value(1));
    assertThat(suspendedNames(moderator)).doesNotContain(ada.username());
    login(ada).andExpect(status().isOk());
  }

  @Test
  void moderatorsCannotBeSuspended() throws Exception {
    Session moderator = moderator();
    Session target = moderator();
    String report = reportAndFind(moderator, "/api/v1/users/" + target.id(), target.id().toString());

    decide(moderator, report, "{\"verdict\":\"SUSPEND\"}").andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.code").value("suspension.moderator"));
    decide(moderator, report, "{\"verdict\":\"SUSPEND\",\"suspensionDays\":0}").andExpect(status().isBadRequest());
  }

  private Session moderator() throws Exception {
    Session session = users().signUp();
    jdbc.update("update users set role = 'ADMIN' where id = ?", session.id());
    return users().login(session.email(), session.username());
  }

  /** Someone reports the target; returns the id of that report in the moderators' queue. */
  private String reportAndFind(Session moderator, String path, String targetId) throws Exception {
    send(users().signUp(), post(path + "/report"), "{\"reason\":\"SPAM\"}").andExpect(status().isAccepted());
    String queue = body(as(moderator, get("/api/v1/admin/reports?limit=50")));
    return JsonPath.<List<String>>read(queue, "$.items[?(@.targetId == '" + targetId + "')].id").getFirst();
  }

  private ResultActions decide(Session moderator, String report, String decision) throws Exception {
    return send(moderator, put("/api/v1/admin/reports/" + report), decision);
  }

  private List<String> suspendedNames(Session moderator) throws Exception {
    return JsonPath.read(body(as(moderator, get("/api/v1/admin/suspensions?limit=50"))), "$.items[*].user.username");
  }

  private String publish(Session author, String content) throws Exception {
    return JsonPath.read(body(send(author, post("/api/v1/posts"), "{\"content\":\"" + content + "\"}")
      .andExpect(status().isCreated())), "$.id");
  }

  private static String message(Session to) {
    return "{\"recipientId\":\"" + to.id() + "\",\"body\":\"Oi\"}";
  }

  private ResultActions login(Session user) throws Exception {
    return login(user, TestUsers.PASSWORD);
  }

  private ResultActions wrongPassword(Session user) throws Exception {
    return login(user, "not-the-password");
  }

  private ResultActions login(Session user, String password) throws Exception {
    return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
      .content("{\"email\":\"" + user.email() + "\",\"password\":\"" + password + "\"}"));
  }

  private List<String> ids(Session reader, String path) throws Exception {
    return JsonPath.read(body(as(reader, get(path))), "$.items[*].id");
  }

  private ResultActions send(Session session, MockHttpServletRequestBuilder request, String json) throws Exception {
    return as(session, request.contentType(MediaType.APPLICATION_JSON).content(json));
  }

  private ResultActions as(Session session, MockHttpServletRequestBuilder request) throws Exception {
    return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, session.bearer()));
  }

  private static String body(ResultActions result) throws Exception {
    return result.andReturn().getResponse().getContentAsString();
  }
}
