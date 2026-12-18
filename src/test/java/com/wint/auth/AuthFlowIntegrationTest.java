package com.wint.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers;
import com.wint.support.TestUsers.Session;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class AuthFlowIntegrationTest extends IntegrationTest {

  @Test
  void loginReturnsAccessTokenAndHttpOnlyRefreshCookie() throws Exception {
    Session session = users().signUp();

    assertThat(session.accessToken()).isNotBlank();
    Cookie cookie = session.refreshCookie();
    assertThat(cookie.isHttpOnly()).isTrue();
    assertThat(cookie.getPath()).isEqualTo("/api/v1/auth");
  }

  /** Inverts the legacy characterization of SEC-01. */
  @Test
  void loginNeverExposesThePasswordHash() throws Exception {
    Session session = users().signUp();

    mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(session.email(), TestUsers.PASSWORD)))
      .andExpect(jsonPath("$.user.password").doesNotExist())
      .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
  }

  @Test
  void wrongPasswordAndUnknownEmailAreIndistinguishable() throws Exception {
    Session session = users().signUp();

    for (String email : new String[] {session.email(), "nobody@wint.dev"}) {
      mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
          .content("{\"email\":\"%s\",\"password\":\"wrong-password\"}".formatted(email)))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }
  }

  @Test
  void loginIssuesAReadableCsrfCookieThatLivesAsLongAsTheRefreshCookie() throws Exception {
    Session session = users().signUp();

    Cookie csrf = session.csrfCookie();
    assertThat(csrf.getValue()).isNotBlank();
    assertThat(csrf.isHttpOnly()).isFalse();
    assertThat(csrf.getPath()).isEqualTo("/");
    assertThat(csrf.getMaxAge()).isEqualTo(session.refreshCookie().getMaxAge());
  }

  /** Both cookies must survive as separate Set-Cookie headers: a servlet setHeader would drop one. */
  @Test
  void loginAndRefreshSendBothCookiesAsSeparateHeaders() throws Exception {
    Session session = users().signUp();

    var login = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(session.email(), TestUsers.PASSWORD)))
      .andReturn().getResponse();
    var refresh = mvc.perform(post("/api/v1/auth/refresh").with(session.cookieAuth())).andReturn().getResponse();

    for (var response : java.util.List.of(login, refresh)) {
      assertThat(response.getHeaders(HttpHeaders.SET_COOKIE))
        .anyMatch(header -> header.startsWith(TestUsers.REFRESH_COOKIE + "="))
        .anyMatch(header -> header.startsWith(TestUsers.CSRF_COOKIE + "="));
    }
  }

  @Test
  void cookieAuthenticatedRequestsWithoutTheCsrfHeaderAreForbidden() throws Exception {
    Session session = users().signUp();

    for (String path : new String[] {"/api/v1/auth/refresh", "/api/v1/auth/logout"}) {
      mvc.perform(post(path).cookie(session.refreshCookie(), session.csrfCookie()))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.type").value("https://wint.dev/problems/csrf"));
      mvc.perform(post(path).cookie(session.refreshCookie(), session.csrfCookie())
          .header(TestUsers.CSRF_HEADER, "forged-token"))
        .andExpect(status().isForbidden());
    }
    mvc.perform(post("/api/v1/auth/refresh").with(session.cookieAuth())).andExpect(status().isOk());
  }

  @Test
  void bearerAuthenticatedRequestsNeedNoCsrfToken() throws Exception {
    Session session = users().signUp();

    mvc.perform(put("/api/v1/users/me").header("Authorization", session.bearer())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"Renamed\",\"presentation\":\"hi\"}"))
      .andExpect(status().isOk());
  }

  @Test
  void refreshRotatesTheTokenAndReturnsTheUser() throws Exception {
    Session session = users().signUp();

    var result = mvc.perform(post("/api/v1/auth/refresh").with(session.cookieAuth()))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.accessToken").isNotEmpty())
      .andExpect(jsonPath("$.user.username").value(session.username()))
      .andReturn();

    Cookie rotated = result.getResponse().getCookie(TestUsers.REFRESH_COOKIE);
    assertThat(rotated.getValue()).isNotEqualTo(session.refreshCookie().getValue());
    Cookie rotatedCsrf = result.getResponse().getCookie(TestUsers.CSRF_COOKIE);
    assertThat(rotatedCsrf.getValue()).isNotEqualTo(session.csrfCookie().getValue());
  }

  @Test
  void reusingASpentRefreshTokenRevokesTheWholeFamily() throws Exception {
    Session session = users().signUp();
    var response = mvc.perform(post("/api/v1/auth/refresh").with(session.cookieAuth())).andReturn().getResponse();
    Cookie rotated = response.getCookie(TestUsers.REFRESH_COOKIE);
    Cookie csrf = response.getCookie(TestUsers.CSRF_COOKIE);

    mvc.perform(post("/api/v1/auth/refresh").with(TestUsers.cookieAuth(session.refreshCookie(), csrf)))
      .andExpect(status().isUnauthorized());
    mvc.perform(post("/api/v1/auth/refresh").with(TestUsers.cookieAuth(rotated, csrf)))
      .andExpect(status().isUnauthorized());
  }

  /** Inverts the legacy characterization of SEC-05. */
  @Test
  void refreshRejectsAnAccessToken() throws Exception {
    Session session = users().signUp();

    Cookie accessTokenAsRefresh = new Cookie(TestUsers.REFRESH_COOKIE, session.accessToken());
    mvc.perform(post("/api/v1/auth/refresh").with(TestUsers.cookieAuth(accessTokenAsRefresh, session.csrfCookie())))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void refreshWithoutCookieIsUnauthorized() throws Exception {
    Session session = users().signUp();
    Cookie csrf = session.csrfCookie();

    mvc.perform(post("/api/v1/auth/refresh").cookie(csrf).header(TestUsers.CSRF_HEADER, csrf.getValue()))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void logoutRevokesTheRefreshTokenAndClearsTheCookie() throws Exception {
    Session session = users().signUp();

    var result = mvc.perform(post("/api/v1/auth/logout").with(session.cookieAuth()))
      .andExpect(status().isNoContent())
      .andReturn();

    assertThat(result.getResponse().getCookie(TestUsers.REFRESH_COOKIE).getMaxAge()).isZero();
    mvc.perform(post("/api/v1/auth/refresh").with(session.cookieAuth()))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void changingThePasswordSignsOutOtherSessions() throws Exception {
    Session session = users().signUp();

    mvc.perform(put("/api/v1/users/me/password").header("Authorization", session.bearer())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"currentPassword\":\"%s\",\"newPassword\":\"a-brand-new-password\"}"
          .formatted(TestUsers.PASSWORD)))
      .andExpect(status().isNoContent());

    mvc.perform(post("/api/v1/auth/refresh").with(session.cookieAuth()))
      .andExpect(status().isUnauthorized());
  }

  @Test
  void invalidBearerTokenIsUnauthorizedNotServerError() throws Exception {
    mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer not-a-jwt"))
      .andExpect(status().isUnauthorized())
      .andExpect(header().string("WWW-Authenticate", org.hamcrest.Matchers.startsWith("Bearer")))
      .andExpect(jsonPath("$.type").value("https://wint.dev/problems/unauthorized"));
  }

  @Test
  void missingTokenIsAProblemDetail() throws Exception {
    mvc.perform(get("/api/v1/users/me"))
      .andExpect(status().isUnauthorized())
      .andExpect(header().string("Content-Type", "application/problem+json"))
      .andExpect(jsonPath("$.status").value(401))
      .andExpect(jsonPath("$.instance").value("/api/v1/users/me"));
  }
}
