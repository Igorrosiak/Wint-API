package com.wint.migration;

import static org.hamcrest.Matchers.greaterThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

/** The local profile's demo data must keep applying cleanly as the schema evolves. */
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/seed")
class LocalDemoDataTest extends IntegrationTest {

  @Test
  void demoAccountSignsInToAPopulatedFeed() throws Exception {
    String body = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
        .content("{\"email\":\"demo@wint.dev\",\"password\":\"wint-demo-2026\"}"))
      .andExpect(status().isOk())
      .andReturn().getResponse().getContentAsString();
    String token = JsonPath.read(body, "$.accessToken");

    mvc.perform(get("/api/v1/feed?limit=50").header("Authorization", "Bearer " + token))
      .andExpect(jsonPath("$.items.length()").value(greaterThan(10)))
      .andExpect(jsonPath("$.items[0].likeCount").isNumber());
  }
}
