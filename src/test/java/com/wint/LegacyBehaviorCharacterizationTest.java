package com.wint;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Characterization tests: they pin down how the legacy code behaves today,
 * including behavior that is wrong. Each test documents one known issue
 * (see docs/known-issues.md) and is expected to be inverted by the commit
 * that fixes it.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class LegacyBehaviorCharacterizationTest {

  @Container
  @ServiceConnection
  static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Autowired
  MockMvc mvc;

  @Test
  void sec01_userEndpointsExposeThePasswordHash() throws Exception {
    register("ada");
    String token = login("ada");

    mvc.perform(get("/user/username/ada").header("Authorization", "Bearer " + token))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.password", startsWith("$2a$")));
  }

  @Test
  void sec02_anyAuthenticatedUserCanDeleteAnotherUser() throws Exception {
    String victimId = register("victim");
    register("attacker");
    String attackerToken = login("attacker");

    mvc.perform(delete("/user/" + victimId).header("Authorization", "Bearer " + attackerToken))
      .andExpect(status().isOk());
  }

  @Test
  void sec05_refreshEndpointAcceptsAnAccessToken() throws Exception {
    register("grace");
    String accessToken = login("grace");

    mvc.perform(get("/auth/" + accessToken))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.accessToken").exists());
  }

  private String register(String username) throws Exception {
    String body = """
      {"name":"%s","username":"%s","email":"%s@wint.dev","password":"secret123",
       "birthDate":"1990-01-01","role":"USER"}""".formatted(username, username, username);
    String response = mvc.perform(post("/user/").contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isCreated())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(response, "$.id");
  }

  private String login(String username) throws Exception {
    String body = """
      {"email":"%s@wint.dev","password":"secret123"}""".formatted(username);
    String response = mvc.perform(post("/auth/").contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isOk())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(response, "$.accessToken");
  }
}
