package com.wint.ratelimit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wint.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@TestPropertySource(properties = {
  "wint.rate-limit.enabled=true",
  "wint.rate-limit.rules[0].name=login",
  "wint.rate-limit.rules[0].method=POST",
  "wint.rate-limit.rules[0].path=/api/v1/auth/login",
  "wint.rate-limit.rules[0].capacity=3",
  "wint.rate-limit.rules[0].period=1h",
})
class RateLimitIntegrationTest extends IntegrationTest {

  private static final String CREDENTIALS = "{\"email\":\"nobody@wint.dev\",\"password\":\"wrong-password\"}";

  @Test
  void loginAttemptsBeyondTheLimitGet429WithRetryAfter() throws Exception {
    for (int attempt = 0; attempt < 3; attempt++) {
      mvc.perform(login("203.0.113.10")).andExpect(status().isUnauthorized());
    }

    mvc.perform(login("203.0.113.10"))
      .andExpect(status().isTooManyRequests())
      .andExpect(header().exists("Retry-After"))
      .andExpect(jsonPath("$.type").value("https://wint.dev/problems/rate-limited"));
  }

  @Test
  void eachClientHasItsOwnBucket() throws Exception {
    for (int attempt = 0; attempt < 3; attempt++) {
      mvc.perform(login("203.0.113.20")).andExpect(status().isUnauthorized());
    }

    mvc.perform(login("203.0.113.21")).andExpect(status().isUnauthorized());
  }

  private static MockHttpServletRequestBuilder login(String clientAddress) {
    return post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS)
      .with(request -> {
        request.setRemoteAddr(clientAddress);
        return request;
      });
  }
}
