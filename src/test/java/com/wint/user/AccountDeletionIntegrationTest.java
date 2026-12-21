package com.wint.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers;
import com.wint.support.TestUsers.Session;
import com.wint.user.application.AccountDeletionJob;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Deleting an account: the grace period, coming back during it, and what is gone after it (ADR-0016). */
class AccountDeletionIntegrationTest extends IntegrationTest {

  private static final String CONFIRMED = "{\"password\":\"" + TestUsers.PASSWORD + "\"}";

  @Autowired
  private AccountDeletionJob deletionJob;

  @Test
  void aScheduledDeletionHidesTheAccountAndSigningInCancelsIt() throws Exception {
    Session ada = users().signUp();
    String adaPost = publish(ada, "Acho que vou embora");

    Instant dueAt = Instant.parse(JsonPath.read(body(requestDeletion(ada)), "$.dueAt"));

    assertThat(dueAt).isCloseTo(Instant.now().plus(Duration.ofDays(14)), within(1, ChronoUnit.MINUTES));
    mvc.perform(get("/api/v1/users/" + ada.username())).andExpect(status().isNotFound());
    mvc.perform(post("/api/v1/auth/refresh").with(ada.cookieAuth())).andExpect(status().isUnauthorized());
    deletionJob.deleteDue();
    login(ada).andExpect(status().isOk());

    // Called off for good, not just postponed.
    assertThat(jdbc.queryForObject("select deletion_due_at from users where id = ?", Instant.class, ada.id())).isNull();
    mvc.perform(get("/api/v1/posts/" + adaPost)).andExpect(status().isOk());
  }

  @Test
  void afterTheGracePeriodTheAccountIsDeletedForGood() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    String adaPost = publish(ada, "Adeus");
    send(ada, post("/api/v1/conversations"), message(grace)).andExpect(status().isCreated());
    send(ada, post("/api/v1/skills"), "{\"name\":\"Java\",\"description\":\"Backend\",\"icon\":\"java\"}")
      .andExpect(status().isCreated());
    requestDeletion(ada);
    send(grace, post("/api/v1/users/me/deactivation"), CONFIRMED).andExpect(status().isNoContent());
    jdbc.update("update users set deletion_due_at = now() - interval '1 second' where id = ?", ada.id());

    deletionJob.deleteDue();

    assertThat(count("users where id = ?", ada)).isZero();
    assertThat(count("messages where sender_id = ?", ada)).isZero();
    assertThat(count("skills where user_id = ?", ada)).isZero();
    mvc.perform(get("/api/v1/posts/" + adaPost)).andExpect(status().isNotFound());
    login(ada).andExpect(status().isUnauthorized());
    send(ada, post("/api/v1/posts"), "{\"content\":\"?\"}").andExpect(status().isUnauthorized());
    // Only deactivated: kept for as long as its owner stays away.
    login(grace).andExpect(status().isOk());
  }

  private ResultActions requestDeletion(Session user) throws Exception {
    return send(user, post("/api/v1/users/me/deletion"), CONFIRMED).andExpect(status().isAccepted());
  }

  private Integer count(String tableAndFilter, Session user) {
    return jdbc.queryForObject("select count(*) from " + tableAndFilter, Integer.class, user.id());
  }

  private String publish(Session author, String content) throws Exception {
    return JsonPath.read(body(send(author, post("/api/v1/posts"), "{\"content\":\"" + content + "\"}")
      .andExpect(status().isCreated())), "$.id");
  }

  private static String message(Session to) {
    return "{\"recipientId\":\"" + to.id() + "\",\"body\":\"Oi\"}";
  }

  private ResultActions login(Session user) throws Exception {
    return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
      .content("{\"email\":\"" + user.email() + "\",\"password\":\"" + TestUsers.PASSWORD + "\"}"));
  }

  private ResultActions send(Session session, MockHttpServletRequestBuilder request, String json) throws Exception {
    return mvc.perform(request.header(HttpHeaders.AUTHORIZATION, session.bearer())
      .contentType(MediaType.APPLICATION_JSON).content(json));
  }

  private static String body(ResultActions result) throws Exception {
    return result.andReturn().getResponse().getContentAsString();
  }
}
