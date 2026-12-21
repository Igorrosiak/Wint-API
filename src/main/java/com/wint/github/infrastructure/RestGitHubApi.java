package com.wint.github.infrastructure;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.wint.github.application.GitHubApi;
import com.wint.github.application.GitHubProperties;
import com.wint.github.application.GitHubUnavailableException;
import java.net.http.HttpClient;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** GitHub's REST API over HTTP, with short timeouts: a slow GitHub must not hold Wint's threads. */
@Component
class RestGitHubApi implements GitHubApi {

  /** GitHub returns at most 100 repositories a page; members with more show their 100 most recently pushed. */
  private static final int PAGE_SIZE = 100;

  private final RestClient http;

  RestGitHubApi(GitHubProperties properties) {
    HttpClient client = HttpClient.newBuilder().connectTimeout(properties.timeout())
      .followRedirects(HttpClient.Redirect.NORMAL).build();
    JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(client);
    requests.setReadTimeout(properties.timeout());
    this.http = RestClient.builder()
      .baseUrl(properties.apiUrl())
      .requestFactory(requests)
      .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
      .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
      .defaultHeader(HttpHeaders.USER_AGENT, "wint-api")
      .defaultHeaders(headers -> {
        if (properties.token() != null && !properties.token().isBlank()) {
          headers.setBearerAuth(properties.token());
        }
      })
      .build();
  }

  @Override
  public Optional<Account> fetch(String login) {
    try {
      UserJson user = http.get().uri("/users/{login}", login).retrieve().body(UserJson.class);
      if (user == null) {
        throw new GitHubUnavailableException("Empty answer from GitHub", null);
      }
      RepoJson[] repos = http.get()
        .uri("/users/{login}/repos?type=owner&sort=pushed&per_page={size}", login, PAGE_SIZE)
        .retrieve().body(RepoJson[].class);
      return Optional.of(user.toAccount(repos == null ? List.of() : List.of(repos)));
    } catch (HttpClientErrorException.NotFound ex) {
      return Optional.empty();
    } catch (RestClientResponseException ex) {
      // 403 and 429 are GitHub's rate limit; 5xx is GitHub itself. Either way, later may work.
      throw new GitHubUnavailableException("GitHub answered " + HttpStatus.valueOf(ex.getStatusCode().value()), ex);
    } catch (RestClientException ex) {
      throw new GitHubUnavailableException("GitHub did not answer in time", ex);
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  record UserJson(
    String login, @Nullable String name, @JsonProperty("html_url") String htmlUrl,
    @JsonProperty("public_repos") int publicRepos, int followers
  ) {
    Account toAccount(List<RepoJson> repos) {
      return new Account(login, name, htmlUrl, publicRepos, followers, repos.stream().map(RepoJson::toRepo).toList());
    }
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  record RepoJson(
    String name, @Nullable String description, @JsonProperty("html_url") String htmlUrl, @Nullable String language,
    @JsonProperty("stargazers_count") int stars, @JsonProperty("forks_count") int forks, boolean fork,
    boolean archived, @JsonProperty("pushed_at") @Nullable Instant pushedAt
  ) {
    Repo toRepo() {
      return new Repo(name, description, htmlUrl, language, stars, forks, fork, archived, pushedAt);
    }
  }
}
