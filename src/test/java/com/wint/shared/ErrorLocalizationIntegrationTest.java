package com.wint.shared;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

/** Error details follow the request's Accept-Language; clients without one get English. */
class ErrorLocalizationIntegrationTest extends IntegrationTest {

  private static final String BAD_LOGIN = "{\"email\":\"nobody@wint.dev\",\"password\":\"whatever-it-is\"}";

  @Test
  void domainErrorsAreTranslatedAndKeepTheirCode() throws Exception {
    Session ada = users().signUp();

    mvc.perform(put("/api/v1/users/me/following/" + ada.id()).header("Authorization", ada.bearer())
        .header(HttpHeaders.ACCEPT_LANGUAGE, "pt-BR,pt;q=0.9"))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.detail").value("Você não pode seguir a si mesmo"))
      .andExpect(jsonPath("$.code").value("follow.self"));
    mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(BAD_LOGIN)
        .header(HttpHeaders.ACCEPT_LANGUAGE, "pt-BR"))
      .andExpect(jsonPath("$.detail").value("E-mail ou senha incorretos"));
  }

  @Test
  void englishIsTheDefault() throws Exception {
    mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(BAD_LOGIN))
      .andExpect(status().isUnauthorized())
      .andExpect(jsonPath("$.detail").value("Invalid email or password"))
      .andExpect(jsonPath("$.code").value("auth.bad-credentials"));
    mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(BAD_LOGIN)
        .header(HttpHeaders.ACCEPT_LANGUAGE, "de-DE"))
      .andExpect(jsonPath("$.detail").value("Invalid email or password"));
  }

  @Test
  void fieldErrorsAreTranslatedToo() throws Exception {
    String body = """
      {"name":"","username":"a b","email":"nope","password":"short","birthDate":"1995-05-20"}""";

    mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body)
        .header(HttpHeaders.ACCEPT_LANGUAGE, "pt-BR"))
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.detail").value("Alguns campos estão inválidos"))
      .andExpect(jsonPath("$.errors.username").value("deve ter de 3 a 30 letras, números, '.', '_' ou '-'"))
      .andExpect(jsonPath("$.errors.email").value("deve ser um endereço de e-mail bem formado"));
    mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(jsonPath("$.errors.username").value("must be 3-30 letters, digits, '.', '_' or '-'"));
  }
}
