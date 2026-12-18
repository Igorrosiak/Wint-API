package com.wint.shared.web;

import com.wint.shared.security.CurrentUserId;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.ArrayList;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {

  private static final String BEARER = "bearer";

  static {
    // The current user comes from the access token, not from the request: keep it out of the contract.
    SpringDocUtils.getConfig().addAnnotationsToIgnore(CurrentUserId.class);
  }

  @Bean
  OpenAPI wintOpenApi() {
    return new OpenAPI()
      .info(new Info().title("Wint API").version("v1")
        .description("Portfolio-centric social network for tech professionals"))
      .components(new Components().addSecuritySchemes(BEARER,
        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
      .addSecurityItem(new SecurityRequirement().addList(BEARER));
  }

  /**
   * Response records always serialize every component, so their schemas declare every property
   * as required. Request schemas keep the requirements derived from bean validation.
   */
  @Bean
  OpenApiCustomizer responseFieldsAreAlwaysPresent() {
    return openApi -> openApi.getComponents().getSchemas().forEach((name, schema) -> {
      if (!name.endsWith("Request") && schema.getProperties() != null && schema.getRequired() == null) {
        schema.setRequired(new ArrayList<>(schema.getProperties().keySet()));
      }
    });
  }
}
