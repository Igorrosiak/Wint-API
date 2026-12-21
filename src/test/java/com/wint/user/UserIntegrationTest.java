package com.wint.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers;
import com.wint.support.TestUsers.Session;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

class UserIntegrationTest extends IntegrationTest {

  @Test
  void registrationRejectsDuplicateEmailIgnoringCase() throws Exception {
    Session existing = users().signUp();
    String body = """
      {"name":"Copy","username":"another_one","email":"%s","password":"%s"}
      """.formatted(existing.email().toUpperCase(), TestUsers.PASSWORD);

    mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isConflict())
      .andExpect(jsonPath("$.detail").value("Email is already registered"));
  }

  @Test
  void registrationRejectsDuplicateUsername() throws Exception {
    Session existing = users().signUp();
    String body = """
      {"name":"Copy","username":"%s","email":"other-%s","password":"%s"}
      """.formatted(existing.username(), existing.email(), TestUsers.PASSWORD);

    mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isConflict());
  }

  @Test
  void registrationValidatesFieldsAndIgnoresClientRole() throws Exception {
    String body = """
      {"name":"","username":"x","email":"not-an-email","password":"short","role":"ADMIN"}
      """;

    mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors.name").exists())
      .andExpect(jsonPath("$.errors.username").exists())
      .andExpect(jsonPath("$.errors.email").exists())
      .andExpect(jsonPath("$.errors.password").exists());
  }

  @Test
  void publicProfileHidesPrivateFields() throws Exception {
    Session session = users().signUp();

    mvc.perform(get("/api/v1/users/" + session.username()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.id").value(session.id().toString()))
      .andExpect(jsonPath("$.email").doesNotExist())
      .andExpect(jsonPath("$.password").doesNotExist())
      .andExpect(jsonPath("$.birthDate").doesNotExist());
  }

  @Test
  void unknownProfileIsNotFoundWithProblemDetails() throws Exception {
    mvc.perform(get("/api/v1/users/ghost-user-404"))
      .andExpect(status().isNotFound())
      .andExpect(jsonPath("$.type").value("https://wint.dev/problems/not-found"))
      .andExpect(jsonPath("$.status").value(404));
  }

  @Test
  void searchIsPaginated() throws Exception {
    Session session = users().signUp();

    mvc.perform(get("/api/v1/users").param("q", session.username()).param("size", "5"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.content[*].username", hasItem(session.username())))
      .andExpect(jsonPath("$.page.size").value(5));
  }

  @Test
  void searchIgnoresAnyOrderTheClientAsksFor() throws Exception {
    // Sorting by a private column would reveal it: this used to order people by password hash.
    String byName = searchContent("name");

    assertThat(searchContent("passwordHash")).isEqualTo(byName);
    assertThat(searchContent("not-a-field")).isEqualTo(byName);
  }

  private String searchContent(String sort) throws Exception {
    return mvc.perform(get("/api/v1/users").param("sort", sort + ",desc"))
      .andExpect(status().isOk())
      .andReturn().getResponse().getContentAsString();
  }

  @Test
  void searchCapsThePageSize() throws Exception {
    mvc.perform(get("/api/v1/users").param("size", "2000").param("page", "-1"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.page.size").value(50))
      .andExpect(jsonPath("$.page.number").value(0));
  }

  @Test
  void searchTakesWildcardsLiterally() throws Exception {
    Session session = users().signUp();

    for (String wildcard : List.of("%", "\\", session.username().replaceFirst("^u", "_"))) {
      mvc.perform(get("/api/v1/users").param("q", wildcard))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.page.totalElements").value(0));
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"ftp://example.com/me", "file:///etc/passwd", "not a url"})
  void profileLinksMustBeWebAddresses(String link) throws Exception {
    Session session = users().signUp();
    String body = "{\"name\":\"Ada\",\"links\":{\"github\":\"%s\"}}".formatted(link);

    mvc.perform(put("/api/v1/users/me").header("Authorization", session.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors['links.github']").exists());
  }

  @Test
  void profileLinksHaveAMaximumLength() throws Exception {
    Session session = users().signUp();
    String body = "{\"name\":\"Ada\",\"links\":{\"github\":\"https://github.com/%s\"}}".formatted("a".repeat(255));

    mvc.perform(put("/api/v1/users/me").header("Authorization", session.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isBadRequest());
  }

  @Test
  void meRequiresAuthentication() throws Exception {
    mvc.perform(get("/api/v1/users/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void ownerCanUpdateTheirProfile() throws Exception {
    Session session = users().signUp();
    String body = """
      {"name":"Ada Lovelace","presentation":"First programmer",
       "links":{"github":"https://github.com/ada"}}
      """;

    mvc.perform(put("/api/v1/users/me").header("Authorization", session.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.name").value("Ada Lovelace"))
      .andExpect(jsonPath("$.links.github").value("https://github.com/ada"));
  }

  @Test
  void profileLinksMustBeUrls() throws Exception {
    Session session = users().signUp();

    mvc.perform(put("/api/v1/users/me").header("Authorization", session.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Ada\",\"links\":{\"github\":\"nope\"}}"))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors['links.github']").exists());
  }

  @Test
  void changingPasswordRequiresTheCurrentOne() throws Exception {
    Session session = users().signUp();

    mvc.perform(put("/api/v1/users/me/password").header("Authorization", session.bearer())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"currentPassword\":\"wrong-password\",\"newPassword\":\"a-brand-new-password\"}"))
      .andExpect(status().isUnprocessableContent());
  }
}
