package com.wint.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wint.support.IntegrationTest;
import com.wint.support.Mailbox.Message;
import com.wint.support.TestUsers;
import com.wint.support.TestUsers.Session;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AccountEmailIntegrationTest extends IntegrationTest {

  private static final String NEW_PASSWORD = "a-brand-new-passphrase";

  @Test
  void aNewAccountMustConfirmItsEmailBeforePosting() throws Exception {
    Session ada = users().signUpUnverified();
    me(ada).andExpect(jsonPath("$.emailVerified").value(false));
    publish(ada).andExpect(status().isForbidden())
      .andExpect(jsonPath("$.code").value("account.email-unverified"));

    Message email = mailbox.awaitLatest(ada.email());
    assertThat(email.subject()).isEqualTo("Confirm your email address on Wint");
    assertThat(email.text()).contains("http://localhost:5173/verify-email#token=");
    confirm("email-verification", "{\"token\":\"%s\"}".formatted(email.token())).andExpect(status().isNoContent());

    me(ada).andExpect(jsonPath("$.emailVerified").value(true));
    publish(ada).andExpect(status().isCreated());
    confirm("email-verification", "{\"token\":\"%s\"}".formatted(email.token()))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.code").value("account.token-invalid"));
  }

  @Test
  void aNewLinkCanBeRequestedAndOnlyTheNewestWorks() throws Exception {
    Session ada = users().signUpUnverified();
    String first = mailbox.awaitLatest(ada.email()).token();

    mvc.perform(post("/api/v1/users/me/email-verification").header(HttpHeaders.AUTHORIZATION, ada.bearer()))
      .andExpect(status().isAccepted());
    String second = mailbox.awaitMessages(ada.email(), 2).getFirst().token();

    confirm("email-verification", "{\"token\":\"%s\"}".formatted(first)).andExpect(status().isUnprocessableContent());
    confirm("email-verification", "{\"token\":\"%s\"}".formatted(second)).andExpect(status().isNoContent());
    mvc.perform(post("/api/v1/users/me/email-verification").header(HttpHeaders.AUTHORIZATION, ada.bearer()))
      .andExpect(status().isUnprocessableContent())
      .andExpect(jsonPath("$.code").value("account.already-verified"));
  }

  @Test
  void resettingThePasswordSignsOutEverySessionAndTheLinkWorksOnce() throws Exception {
    Session ada = users().signUp();

    requestReset(ada.email(), "pt-BR").andExpect(status().isAccepted());
    Message email = mailbox.awaitLatest(ada.email());
    assertThat(email.subject()).isEqualTo("Redefina sua senha do Wint");
    assertThat(email.text()).contains("Olá, Test " + ada.username() + "!", "/reset-password#token=");
    assertThat(email.html()).contains("Escolher nova senha");

    String body = "{\"token\":\"%s\",\"newPassword\":\"%s\"}".formatted(email.token(), NEW_PASSWORD);
    confirm("password-reset", body).andExpect(status().isNoContent());

    mvc.perform(post("/api/v1/auth/refresh").with(ada.cookieAuth())).andExpect(status().isUnauthorized());
    login(ada.email(), TestUsers.PASSWORD).andExpect(status().isUnauthorized());
    login(ada.email(), NEW_PASSWORD).andExpect(status().isOk());
    confirm("password-reset", body).andExpect(status().isUnprocessableContent());
  }

  @Test
  void anUnknownAddressGetsTheSameAnswerAndNoEmail() throws Exception {
    Session ada = users().signUp();

    requestReset("nobody-" + ada.username() + "@wint.dev", "en").andExpect(status().isAccepted());
    requestReset(ada.email(), "en").andExpect(status().isAccepted());

    List<Message> sent = mailbox.awaitMessages(ada.email(), 1);
    assertThat(sent.getFirst().subject()).isEqualTo("Reset your Wint password");
    assertThat(mailbox.messages("nobody-" + ada.username() + "@wint.dev")).isEmpty();
  }

  @Test
  void theNameInAnEmailIsNeverMarkup() throws Exception {
    String username = "eve_" + UUID.randomUUID().toString().substring(0, 8);
    String email = username + "@wint.dev";
    String body = """
      {"name":"<b>Eve</b>","username":"%s","email":"%s","password":"%s","birthDate":"1990-01-01"}"""
      .formatted(username, email, TestUsers.PASSWORD);
    mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
      .andExpect(status().isCreated());

    assertThat(mailbox.awaitLatest(email).html())
      .contains("&lt;b&gt;Eve&lt;/b&gt;").doesNotContain("<b>Eve</b>");
  }

  private ResultActions me(Session session) throws Exception {
    return mvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, session.bearer()));
  }

  private ResultActions publish(Session session) throws Exception {
    return mvc.perform(post("/api/v1/posts").header(HttpHeaders.AUTHORIZATION, session.bearer())
      .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Hello\"}"));
  }

  private ResultActions requestReset(String email, String language) throws Exception {
    return mvc.perform(post("/api/v1/auth/password-reset").header(HttpHeaders.ACCEPT_LANGUAGE, language)
      .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"%s\"}".formatted(email)));
  }

  private ResultActions confirm(String flow, String body) throws Exception {
    return mvc.perform(post("/api/v1/auth/" + flow + "/confirm")
      .contentType(MediaType.APPLICATION_JSON).content(body));
  }

  private ResultActions login(String email, String password) throws Exception {
    return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
      .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)));
  }
}
