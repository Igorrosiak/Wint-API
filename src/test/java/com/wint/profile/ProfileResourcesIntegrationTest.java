package com.wint.profile;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.MediaType;
import java.util.stream.Stream;

/**
 * Skills, portfolio items, works and blogs share the same ownership contract:
 * public listing by owner, and create/update/delete restricted to the owner.
 */
class ProfileResourcesIntegrationTest extends IntegrationTest {

  static Stream<Arguments> resources() {
    return Stream.of(
      Arguments.of("skills", "{\"name\":\"Java\",\"description\":\"Backend\",\"icon\":\"java\"}",
        "{\"name\":\"Kotlin\",\"description\":\"JVM\",\"icon\":\"kotlin\"}", "name", "Kotlin"),
      Arguments.of("curriculums", "{\"name\":\"Wint\",\"tag\":\"web\",\"image\":\"https://img.dev/a.png\"}",
        "{\"name\":\"Wint v2\",\"tag\":\"web\",\"image\":\"https://img.dev/b.png\"}", "name", "Wint v2"),
      Arguments.of("works", work("2023-01-01", null), work("2022-03-01", "2023-01-01"), "startDate", "2022-03-01"),
      Arguments.of("blogs", blog("Hello"), blog("Hello again"), "title", "Hello again")
    );
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("resources")
  void ownerManagesTheResourceAndEveryoneCanList(
    String path, String createBody, String updateBody, String field, String updatedValue
  ) throws Exception {
    Session owner = users().signUp();
    String id = create(owner, path, createBody);

    mvc.perform(get("/api/v1/users/" + owner.id() + "/" + path))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[0].id").value(id))
      .andExpect(jsonPath("$[0].ownerId").value(owner.id().toString()));

    mvc.perform(put("/api/v1/" + path + "/" + id).header("Authorization", owner.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$." + field).value(updatedValue));

    mvc.perform(delete("/api/v1/" + path + "/" + id).header("Authorization", owner.bearer()))
      .andExpect(status().isNoContent());
    mvc.perform(get("/api/v1/users/" + owner.id() + "/" + path)).andExpect(jsonPath("$.length()").value(0));
  }

  /** Inverts the legacy characterization of SEC-02. */
  @ParameterizedTest(name = "{0}")
  @MethodSource("resources")
  void otherUsersCannotChangeTheResource(String path, String createBody, String updateBody) throws Exception {
    Session owner = users().signUp();
    Session intruder = users().signUp();
    String id = create(owner, path, createBody);

    mvc.perform(put("/api/v1/" + path + "/" + id).header("Authorization", intruder.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
      .andExpect(status().isForbidden());
    mvc.perform(delete("/api/v1/" + path + "/" + id).header("Authorization", intruder.bearer()))
      .andExpect(status().isForbidden());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("resources")
  void writingRequiresAuthentication(String path, String createBody) throws Exception {
    mvc.perform(post("/api/v1/" + path).contentType(MediaType.APPLICATION_JSON).content(createBody))
      .andExpect(status().isUnauthorized());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("resources")
  void unknownResourceIsNotFound(String path, String createBody, String updateBody) throws Exception {
    Session owner = users().signUp();

    mvc.perform(put("/api/v1/" + path + "/0190f0c4-0000-7000-8000-000000000000")
        .header("Authorization", owner.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(updateBody))
      .andExpect(status().isNotFound());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("resources")
  void invalidPayloadIsRejected(String path) throws Exception {
    Session owner = users().signUp();

    mvc.perform(post("/api/v1/" + path).header("Authorization", owner.bearer())
        .contentType(MediaType.APPLICATION_JSON).content("{}"))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors").isMap());
  }

  @org.junit.jupiter.api.Test
  void workEndDateCannotPrecedeStartDate() throws Exception {
    Session owner = users().signUp();

    mvc.perform(post("/api/v1/works").header("Authorization", owner.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(work("2023-05-01", "2023-01-01")))
      .andExpect(status().isUnprocessableContent());
  }

  @org.junit.jupiter.api.Test
  void blogIsPublicAndListingOmitsTheBody() throws Exception {
    Session owner = users().signUp();
    String id = create(owner, "blogs", blog("Readable"));

    mvc.perform(get("/api/v1/blogs/" + id))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.content").value("Long enough body"))
      .andExpect(jsonPath("$.publishedAt").exists());
    mvc.perform(get("/api/v1/users/" + owner.id() + "/blogs"))
      .andExpect(jsonPath("$[0].content").doesNotExist());
  }

  private String create(Session owner, String path, String body) throws Exception {
    String response = mvc.perform(post("/api/v1/" + path).header("Authorization", owner.bearer())
        .contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isCreated())
      .andReturn().getResponse().getContentAsString();
    return JsonPath.read(response, "$.id");
  }

  private static String work(String start, String end) {
    String endJson = end == null ? "null" : "\"" + end + "\"";
    return """
      {"role":"Backend Developer","localization":"Florianopolis","startDate":"%s","endDate":%s,
       "tags":["Java","Spring"],"occupations":["APIs"]}
      """.formatted(start, endJson);
  }

  private static String blog(String title) {
    return """
      {"title":"%s","description":"Short","content":"Long enough body"}
      """.formatted(title);
  }
}
