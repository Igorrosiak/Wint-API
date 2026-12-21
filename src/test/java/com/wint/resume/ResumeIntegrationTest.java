package com.wint.resume;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ResumeIntegrationTest extends IntegrationTest {

  @Test
  void thePdfHoldsThePublicProfileAndNothingPrivate() throws Exception {
    Session ada = withResume();

    byte[] pdf = mvc.perform(get("/api/v1/users/{username}/resume.pdf", ada.username()))
      .andExpect(status().isOk())
      .andExpect(content().contentType(MediaType.APPLICATION_PDF))
      .andExpect(header().string("Content-Disposition",
        "attachment; filename=\"curriculo-" + ada.username() + ".pdf\""))
      .andReturn().getResponse().getContentAsByteArray();

    try (PDDocument document = Loader.loadPDF(pdf)) {
      String text = new PDFTextStripper().getText(document);
      assertThat(text).contains("Ada Teste", "Engenheira de software — São Paulo", "jan. 2022 — atual",
        "Modelou a máquina analítica", "Java", "Analytical Engine", "Gerado pela Wint");
      // An emoji the standard fonts cannot draw becomes "?" instead of failing the whole PDF.
      assertThat(text).contains("Programação ?");
      assertThat(text).doesNotContain(ada.email());
      assertThat(document.getDocumentInformation().getTitle()).isEqualTo("Currículo de Ada Teste");
    }
  }

  @Test
  void thePublicPageHasLinkPreviewTagsAndEscapesUserText() throws Exception {
    Session ada = withResume();

    String html = mvc.perform(get("/u/{username}", ada.username().toUpperCase()))
      .andExpect(status().isOk())
      .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
      .andExpect(header().string("Content-Security-Policy", org.hamcrest.Matchers.containsString("default-src 'none'")))
      .andReturn().getResponse().getContentAsString();

    assertThat(html)
      .contains("<meta property=\"og:title\" content=\"Ada Teste (@" + ada.username() + ") · Wint\">")
      .contains("<meta property=\"og:url\" content=\"http://localhost:5173/u/" + ada.username() + "\">")
      .contains("og:description\" content=\"Programação ✨ &lt;script&gt;alert(1)&lt;/script&gt;")
      .contains("href=\"http://localhost:5173/api/v1/users/" + ada.username() + "/resume.pdf\"")
      .contains("Engenheira de software")
      .doesNotContain("<script>")
      .doesNotContain(ada.email());
  }

  @Test
  void unknownMembersHaveNeitherPageNorPdf() throws Exception {
    mvc.perform(get("/u/nobody-at-all"))
      .andExpect(status().isNotFound())
      .andExpect(content().string(org.hamcrest.Matchers.containsString("Perfil não encontrado")));
    mvc.perform(get("/api/v1/users/nobody-at-all/resume.pdf"))
      .andExpect(status().isNotFound());
  }

  private Session withResume() throws Exception {
    Session ada = users().signUp();
    jdbc.update("update users set name = 'Ada Teste', presentation = ? where id = ?",
      "Programação ✨ <script>alert(1)</script>", ada.id());
    send(ada, "/api/v1/works", """
      {"role":"Engenheira de software","localization":"São Paulo","startDate":"2022-01-10","endDate":null,
       "tags":["Java","Spring"],"occupations":["Modelou a máquina analítica"]}""");
    send(ada, "/api/v1/skills", "{\"name\":\"Java\",\"description\":\"Backend\",\"icon\":\"java\"}");
    send(ada, "/api/v1/curriculums",
      "{\"name\":\"Analytical Engine\",\"tag\":\"Hardware\",\"image\":\"https://example.com/engine.png\"}");
    return ada;
  }

  private void send(Session user, String path, String json) throws Exception {
    mvc.perform(post(path).header("Authorization", user.bearer()).contentType(MediaType.APPLICATION_JSON).content(json))
      .andExpect(status().isCreated());
  }
}
