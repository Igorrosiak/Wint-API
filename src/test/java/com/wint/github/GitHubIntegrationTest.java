package com.wint.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class GitHubIntegrationTest extends IntegrationTest {

  private static final FakeGitHub GITHUB = new FakeGitHub();

  @DynamicPropertySource
  static void github(DynamicPropertyRegistry registry) {
    registry.add("wint.github.api-url", GITHUB::url);
    // The pause after a failure would reach the other tests; GitHubServiceTest covers it.
    registry.add("wint.github.pause", () -> "0s");
  }

  @Test
  void showsTheMostStarredOwnRepositoriesAndLanguagesThenServesThemFromTheCache() throws Exception {
    String login = login();
    githubHas(login, """
      [
        {"name":"small","html_url":"https://github.com/x/small","language":"Java","stargazers_count":1,
         "forks_count":0,"fork":false,"archived":false,"pushed_at":"2026-12-01T10:00:00Z"},
        {"name":"star","description":"The famous one","html_url":"https://github.com/x/star","language":"Java",
         "stargazers_count":120,"forks_count":9,"fork":false,"archived":false,"pushed_at":"2026-11-01T10:00:00Z"},
        {"name":"forked","html_url":"https://github.com/x/forked","language":"Go","stargazers_count":999,
         "forks_count":0,"fork":true,"archived":false,"pushed_at":"2026-12-02T10:00:00Z"},
        {"name":"old","html_url":"https://github.com/x/old","language":"Go","stargazers_count":500,
         "forks_count":0,"fork":false,"archived":true,"pushed_at":"2020-01-01T10:00:00Z"},
        {"name":"web","html_url":"https://github.com/x/web","language":"TypeScript","stargazers_count":7,
         "forks_count":1,"fork":false,"archived":false,"pushed_at":null}
      ]""");
    Session ada = linkedTo("https://github.com/" + login.toUpperCase() + "/");

    mvc.perform(get("/api/v1/users/{id}/github", ada.id()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.login").value(login))
      .andExpect(jsonPath("$.followers").value(42))
      .andExpect(jsonPath("$.repositories[*].name").value(org.hamcrest.Matchers.contains("star", "web", "small")))
      .andExpect(jsonPath("$.repositories[0].description").value("The famous one"))
      .andExpect(jsonPath("$.languages[0].name").value("Java"))
      .andExpect(jsonPath("$.languages[0].repositories").value(2))
      .andExpect(jsonPath("$.languages[1].name").value("TypeScript"));
    int calls = GITHUB.requests();

    mvc.perform(get("/api/v1/users/{id}/github", ada.id())).andExpect(status().isOk());
    assertThat(GITHUB.requests()).isEqualTo(calls);
  }

  @Test
  void aProfileWithoutGitHubHasNoOverview() throws Exception {
    Session ada = users().signUp();

    mvc.perform(get("/api/v1/users/{id}/github", ada.id()))
      .andExpect(status().isNotFound())
      .andExpect(jsonPath("$.code").value("github.not-linked"));
  }

  @Test
  void anUnknownLoginIsRememberedAsMissing() throws Exception {
    Session ada = linkedTo("https://github.com/" + login());

    mvc.perform(get("/api/v1/users/{id}/github", ada.id()))
      .andExpect(status().isNotFound())
      .andExpect(jsonPath("$.code").value("github.missing"));
    int calls = GITHUB.requests();
    mvc.perform(get("/api/v1/users/{id}/github", ada.id())).andExpect(status().isNotFound());
    assertThat(GITHUB.requests()).isEqualTo(calls);
  }

  @Test
  void whenGitHubFailsAStaleCopyIsServedAndWithoutOneTheAnswerIs503() throws Exception {
    String login = login();
    githubHas(login, "[]");
    Session ada = linkedTo("https://github.com/" + login);
    mvc.perform(get("/api/v1/users/{id}/github", ada.id())).andExpect(status().isOk());
    jdbc.update("update github_profiles set fetched_at = now() - interval '7 hours' where user_id = ?", ada.id());
    GITHUB.answer("/users/" + login, 503, "{}");

    mvc.perform(get("/api/v1/users/{id}/github", ada.id()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.login").value(login));

    String other = login();
    GITHUB.answer("/users/" + other, 403, "{\"message\":\"API rate limit exceeded\"}");
    Session grace = linkedTo("https://github.com/" + other);
    mvc.perform(get("/api/v1/users/{id}/github", grace.id()))
      .andExpect(status().isServiceUnavailable())
      .andExpect(jsonPath("$.code").value("github.unavailable"));
  }

  @Test
  void changingTheLinkFetchesTheNewAccount() throws Exception {
    String first = login();
    String second = login();
    githubHas(first, "[]");
    githubHas(second, "[]");
    Session ada = linkedTo("https://github.com/" + first);
    mvc.perform(get("/api/v1/users/{id}/github", ada.id())).andExpect(jsonPath("$.login").value(first));

    jdbc.update("update users set github_link = ? where id = ?", "https://github.com/" + second, ada.id());

    mvc.perform(get("/api/v1/users/{id}/github", ada.id())).andExpect(jsonPath("$.login").value(second));
  }

  private static String login() {
    return "dev-" + UUID.randomUUID().toString().substring(0, 8);
  }

  private static void githubHas(String login, String repos) {
    GITHUB.answer("/users/" + login, 200, """
      {"login":"%s","name":"Dev %s","html_url":"https://github.com/%s","public_repos":5,"followers":42}
      """.formatted(login, login, login));
    GITHUB.answer("/users/" + login + "/repos", 200, repos);
  }

  private Session linkedTo(String link) throws Exception {
    Session session = users().signUp();
    jdbc.update("update users set github_link = ? where id = ?", link, session.id());
    return session;
  }
}
