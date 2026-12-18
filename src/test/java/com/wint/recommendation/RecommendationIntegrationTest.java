package com.wint.recommendation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class RecommendationIntegrationTest extends IntegrationTest {

  private static final String BODY = "{\"description\":\"Great teammate\",\"relationship\":\"Worked together\"}";

  @Test
  void recommendationIsListedWithItsAuthor() throws Exception {
    Session author = users().signUp();
    Session recipient = users().signUp();

    recommend(author, recipient.id()).andExpect(status().isCreated());

    mvc.perform(get("/api/v1/users/" + recipient.id() + "/recommendations"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[0].author.username").value(author.username()))
      .andExpect(jsonPath("$[0].description").value("Great teammate"));
  }

  @Test
  void usersCannotRecommendThemselves() throws Exception {
    Session user = users().signUp();

    recommend(user, user.id()).andExpect(status().isUnprocessableContent());
  }

  @Test
  void aUserRecommendsAnotherOnlyOnce() throws Exception {
    Session author = users().signUp();
    Session recipient = users().signUp();
    recommend(author, recipient.id()).andExpect(status().isCreated());

    recommend(author, recipient.id()).andExpect(status().isConflict());
  }

  @Test
  void recipientMustExist() throws Exception {
    Session author = users().signUp();

    recommend(author, UUID.randomUUID()).andExpect(status().isNotFound());
  }

  @Test
  void onlyTheAuthorEdits() throws Exception {
    Session author = users().signUp();
    Session recipient = users().signUp();
    String id = idOf(recommend(author, recipient.id()));
    String edited = "{\"description\":\"Even better\",\"relationship\":\"Manager\"}";

    mvc.perform(put("/api/v1/recommendations/" + id).header("Authorization", recipient.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(edited))
      .andExpect(status().isForbidden());
    mvc.perform(put("/api/v1/recommendations/" + id).header("Authorization", author.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(edited))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.relationship").value("Manager"));
  }

  @Test
  void recipientCanRemoveButStrangersCannot() throws Exception {
    Session author = users().signUp();
    Session recipient = users().signUp();
    Session stranger = users().signUp();
    String id = idOf(recommend(author, recipient.id()));

    mvc.perform(delete("/api/v1/recommendations/" + id).header("Authorization", stranger.bearer()))
      .andExpect(status().isForbidden());
    mvc.perform(delete("/api/v1/recommendations/" + id).header("Authorization", recipient.bearer()))
      .andExpect(status().isNoContent());
  }

  private ResultActions recommend(Session author, UUID recipientId) throws Exception {
    return mvc.perform(post("/api/v1/users/" + recipientId + "/recommendations")
      .header("Authorization", author.bearer())
      .contentType(MediaType.APPLICATION_JSON).content(BODY));
  }

  private static String idOf(ResultActions actions) throws Exception {
    return JsonPath.read(actions.andReturn().getResponse().getContentAsString(), "$.id");
  }
}
