package com.wint.architecture;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wint.support.IntegrationTest;
import org.junit.jupiter.api.Test;

/** The published contract is consumed by generated clients, so its shape is tested too. */
class OpenApiContractTest extends IntegrationTest {

  @Test
  void currentUserIsNotExposedAsARequestParameter() throws Exception {
    mvc.perform(get("/v3/api-docs"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.paths['/api/v1/skills'].post.parameters").doesNotExist())
      .andExpect(jsonPath("$.paths['/api/v1/users/{userId}/recommendations'].post.parameters[*].name")
        .value(contains("userId")));
  }

  @Test
  void responseFieldsAreRequiredAndOptionalRequestFieldsAreNot() throws Exception {
    mvc.perform(get("/v3/api-docs"))
      .andExpect(jsonPath("$.components.schemas.UserAccount.required").isArray())
      .andExpect(jsonPath("$.components.schemas.SocialLinksRequest.required").doesNotExist())
      .andExpect(jsonPath("$.components.schemas.WorkRequest.required[*]").value(
        not(hasItem("endDate"))));
  }

  /** JSpecify {@code @Nullable} on a response component is published, so clients type it as nullable. */
  @Test
  void nullableResponseFieldsArePublishedAsNullable() throws Exception {
    mvc.perform(get("/v3/api-docs"))
      .andExpect(jsonPath("$.components.schemas.WorkResponse.properties.endDate.type").value(hasItem("null")))
      .andExpect(jsonPath("$.components.schemas.UserAccount.properties.presentation.type").value(hasItem("null")))
      .andExpect(jsonPath("$.components.schemas.UserAccount.properties.name.type").value(not(hasItem("null"))));
  }

  /** A nullable reference is "that schema or null", never "that schema or anything". */
  @Test
  void nullableReferencesArePublishedAsReferenceOrNull() throws Exception {
    mvc.perform(get("/v3/api-docs"))
      .andExpect(jsonPath("$.components.schemas.ReportView.properties.reporter.anyOf[0]['$ref']")
        .value("#/components/schemas/UserSummary"))
      .andExpect(jsonPath("$.components.schemas.ReportView.properties.reporter.anyOf[1].type")
        .value("null"));
  }

  @Test
  void bearerAuthenticationIsDocumented() throws Exception {
    mvc.perform(get("/v3/api-docs"))
      .andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"));
  }
}
