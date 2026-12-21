package com.wint.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class MessagingIntegrationTest extends IntegrationTest {

  @Test
  void aFirstMessageStartsTheConversationAndRepliesContinueIt() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();

    String conversationId = JsonPath.read(body(start(ada, grace, "Oi Grace!").andExpect(status().isCreated())),
      "$.conversationId");
    String again = body(start(ada, grace, "Tudo bem?"));
    assertThat(JsonPath.<String>read(again, "$.conversationId")).isEqualTo(conversationId);

    mvc.perform(get("/api/v1/conversations/unread-count").header("Authorization", grace.bearer()))
      .andExpect(jsonPath("$.count").value(1));
    mvc.perform(get("/api/v1/conversations").header("Authorization", grace.bearer()))
      .andExpect(jsonPath("$.items[0].id").value(conversationId))
      .andExpect(jsonPath("$.items[0].other.username").value(ada.username()))
      .andExpect(jsonPath("$.items[0].lastMessage.body").value("Tudo bem?"))
      .andExpect(jsonPath("$.items[0].unread").value(true));
    mvc.perform(get("/api/v1/conversations").header("Authorization", ada.bearer()))
      .andExpect(jsonPath("$.items[0].unread").value(false));

    String reply = body(mvc.perform(post("/api/v1/conversations/{id}/messages", conversationId)
      .header("Authorization", grace.bearer()).contentType(MediaType.APPLICATION_JSON)
      .content("{\"body\":\" Tudo! \"}")));
    mvc.perform(get("/api/v1/conversations/{id}/messages", conversationId).header("Authorization", ada.bearer()))
      .andExpect(jsonPath("$.items[*].body").value(contains("Tudo!", "Tudo bem?", "Oi Grace!")));
    mvc.perform(get("/api/v1/conversations/with/{id}", grace.id()).header("Authorization", ada.bearer()))
      .andExpect(jsonPath("$.id").value(conversationId))
      .andExpect(jsonPath("$.unread").value(true));

    read(ada, conversationId, JsonPath.read(reply, "$.id")).andExpect(status().isNoContent());
    mvc.perform(get("/api/v1/conversations/unread-count").header("Authorization", ada.bearer()))
      .andExpect(jsonPath("$.count").value(0));
    mvc.perform(get("/api/v1/conversations/{id}", conversationId).header("Authorization", grace.bearer()))
      .andExpect(jsonPath("$.otherLastReadMessageId").value(JsonPath.<String>read(reply, "$.id")));
  }

  @Test
  void onlyItsMembersSeeAConversation() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    Session mallory = users().signUp();
    String conversationId = JsonPath.read(body(start(ada, grace, "Só entre nós")), "$.conversationId");

    mvc.perform(get("/api/v1/conversations/{id}/messages", conversationId).header("Authorization", mallory.bearer()))
      .andExpect(status().isNotFound());
    mvc.perform(post("/api/v1/conversations/{id}/messages", conversationId).header("Authorization", mallory.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"oi\"}"))
      .andExpect(status().isNotFound());
    mvc.perform(get("/api/v1/conversations").header("Authorization", mallory.bearer()))
      .andExpect(jsonPath("$.items").isEmpty());
    mvc.perform(get("/api/v1/conversations")).andExpect(status().isUnauthorized());
  }

  @Test
  void nobodyWritesToThemselvesUnverifiedOrAcrossABlock() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    Session unverified = users().signUpUnverified();

    start(ada, ada, "eu").andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.code").value("message.self"));
    start(unverified, grace, "oi").andExpect(status().isForbidden())
      .andExpect(jsonPath("$.code").value("message.unverified"));
    start(ada, grace, "x".repeat(2001)).andExpect(status().isBadRequest());

    String conversationId = JsonPath.read(body(start(ada, grace, "antes do bloqueio")), "$.conversationId");
    mvc.perform(put("/api/v1/users/me/blocks/{id}", ada.id()).header("Authorization", grace.bearer()))
      .andExpect(status().isNoContent());

    start(ada, grace, "depois").andExpect(status().isForbidden())
      .andExpect(jsonPath("$.code").value("moderation.blocked"));
    mvc.perform(post("/api/v1/conversations/{id}/messages", conversationId).header("Authorization", grace.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"body\":\"oi\"}"))
      .andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/conversations").header("Authorization", ada.bearer()))
      .andExpect(jsonPath("$.items").isEmpty());
    mvc.perform(get("/api/v1/conversations/unread-count").header("Authorization", grace.bearer()))
      .andExpect(jsonPath("$.count").value(0));
  }

  @Test
  void theInboxPagesByLatestActivity() throws Exception {
    Session me = users().signUp();
    List<Session> people = List.of(users().signUp(), users().signUp(), users().signUp());
    for (Session person : people) {
      start(person, me, "oi de " + person.username());
    }
    start(people.getFirst(), me, "de novo");

    String page = body(mvc.perform(get("/api/v1/conversations?limit=2").header("Authorization", me.bearer())));
    assertThat(JsonPath.<List<String>>read(page, "$.items[*].other.username"))
      .containsExactly(people.get(0).username(), people.get(2).username());
    String next = body(mvc.perform(get("/api/v1/conversations?limit=2&cursor=" + JsonPath.read(page, "$.nextCursor"))
      .header("Authorization", me.bearer())));
    assertThat(JsonPath.<List<String>>read(next, "$.items[*].other.username"))
      .containsExactly(people.get(1).username());
  }

  private ResultActions start(Session from, Session to, String text) throws Exception {
    return mvc.perform(post("/api/v1/conversations").header("Authorization", from.bearer())
      .contentType(MediaType.APPLICATION_JSON)
      .content("{\"recipientId\":\"%s\",\"body\":\"%s\"}".formatted(to.id(), text)));
  }

  private ResultActions read(Session reader, String conversationId, String messageId) throws Exception {
    return mvc.perform(put("/api/v1/conversations/{id}/read", conversationId).header("Authorization", reader.bearer())
      .contentType(MediaType.APPLICATION_JSON).content("{\"messageId\":\"" + messageId + "\"}"));
  }

  private static String body(ResultActions result) throws Exception {
    return result.andReturn().getResponse().getContentAsString();
  }
}
