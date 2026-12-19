package com.wint.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Registers and signs in throwaway users so every test owns its data. */
public record TestUsers(MockMvc mvc, JdbcTemplate jdbc) {

  public static final String PASSWORD = "correct-horse-battery";
  public static final String REFRESH_COOKIE = "wint_refresh";
  public static final String CSRF_COOKIE = "XSRF-TOKEN";
  public static final String CSRF_HEADER = "X-XSRF-TOKEN";

  public record Session(
    UUID id, String username, String email, String accessToken, Cookie refreshCookie, Cookie csrfCookie
  ) {

    public String bearer() {
      return "Bearer " + accessToken;
    }

    /** Sends the refresh cookie the way the SPA does: with the CSRF cookie echoed in the header. */
    public RequestPostProcessor cookieAuth() {
      return TestUsers.cookieAuth(refreshCookie, csrfCookie);
    }
  }

  public static RequestPostProcessor cookieAuth(Cookie refreshCookie, Cookie csrfCookie) {
    return request -> {
      request.setCookies(refreshCookie, csrfCookie);
      request.addHeader(CSRF_HEADER, csrfCookie.getValue());
      return request;
    };
  }

  /** A user who already confirmed their email, as most tests need: only verified users may post. */
  public Session signUp() throws Exception {
    Session session = signUpUnverified();
    jdbc.update("update users set email_verified_at = now() where id = ?", session.id());
    return session;
  }

  public Session signUpUnverified() throws Exception {
    String username = "user_" + UUID.randomUUID().toString().substring(0, 8);
    String email = username + "@wint.dev";
    String body = """
      {"name":"Test %s","username":"%s","email":"%s","password":"%s","birthDate":"1995-05-20"}
      """.formatted(username, username, email, PASSWORD);
    mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isCreated());
    return login(email, username);
  }

  public Session login(String email, String username) throws Exception {
    MvcResult result = mvc.perform(post("/api/v1/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD)))
      .andExpect(status().isOk())
      .andReturn();
    String json = result.getResponse().getContentAsString();
    return new Session(
      UUID.fromString(JsonPath.read(json, "$.user.id")), username, email,
      JsonPath.read(json, "$.accessToken"), result.getResponse().getCookie(REFRESH_COOKIE),
      result.getResponse().getCookie(CSRF_COOKIE)
    );
  }
}
