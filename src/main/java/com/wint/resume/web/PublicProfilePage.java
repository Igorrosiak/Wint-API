package com.wint.resume.web;

import com.wint.curriculum.Portfolio;
import com.wint.resume.application.Resume;
import com.wint.resume.application.ResumeText;
import com.wint.skill.SkillList;
import com.wint.work.WorkHistory;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.web.util.HtmlUtils;

/** The HTML of the public profile page. Every piece of user text goes through {@link #e}. */
final class PublicProfilePage {

  private static final int PREVIEW_LENGTH = 200;

  private static final String STYLE = """
    body{margin:0;font-family:system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;color:#111827;background:#f9fafb}
    main{max-width:760px;margin:0 auto;padding:40px 24px 64px}
    header{display:flex;gap:20px;align-items:center}
    img.avatar{width:96px;height:96px;border-radius:50%;object-fit:cover}
    h1{margin:0;font-size:2rem} .muted{color:#4b5563} h2{color:#3730a3;font-size:.85rem;letter-spacing:.2em;
    text-transform:uppercase;border-bottom:1px solid #c7d2fe;padding-bottom:6px;margin-top:36px}
    h3{margin:16px 0 2px;font-size:1.05rem} ul{padding-left:20px} .tags{color:#3730a3;font-size:.9rem}
    .actions{display:flex;flex-wrap:wrap;gap:12px;margin-top:24px}
    .actions a{padding:10px 18px;border-radius:999px;text-decoration:none;font-weight:600}
    .primary{background:#3730a3;color:#fff} .secondary{border:1px solid #3730a3;color:#3730a3}
    p.about{white-space:pre-line;line-height:1.6}
    """;

  private PublicProfilePage() {
  }

  static String of(Resume resume) {
    var profile = resume.profile();
    String title = "%s (@%s) · Wint".formatted(profile.name(), profile.username());
    String description = ResumeText.summary(resume, PREVIEW_LENGTH);
    @Nullable String image = profile.avatarUrl() == null ? null : origin(resume) + profile.avatarUrl();
    return document(title, head(resume, title, description, image), body(resume, image));
  }

  static String notFound(String username) {
    String body = "<main><h1>Perfil não encontrado</h1><p class=\"muted\">Não existe ninguém com o username @"
      + e(username) + " na Wint.</p></main>";
    return document("Perfil não encontrado · Wint", "<meta name=\"robots\" content=\"noindex\">", body);
  }

  private static String document(String title, String head, String body) {
    return "<!doctype html><html lang=\"pt-BR\"><head><meta charset=\"utf-8\">"
      + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><title>" + e(title) + "</title>"
      + head + "<style>" + STYLE + "</style></head><body>" + body + "</body></html>";
  }

  private static String head(Resume resume, String title, String description, @Nullable String image) {
    String url = resume.links().publicPage();
    return meta("name", "description", description)
      + "<link rel=\"canonical\" href=\"" + e(url) + "\">"
      + meta("property", "og:type", "profile") + meta("property", "og:site_name", "Wint")
      + meta("property", "og:title", title) + meta("property", "og:description", description)
      + meta("property", "og:url", url) + meta("property", "og:locale", "pt_BR")
      + meta("property", "profile:username", resume.profile().username())
      + (image == null ? "" : meta("property", "og:image", image))
      + meta("name", "twitter:card", "summary") + meta("name", "twitter:title", title)
      + meta("name", "twitter:description", description);
  }

  private static String body(Resume resume, @Nullable String image) {
    var profile = resume.profile();
    String presentation = profile.presentation();
    return "<main><header>"
      + (image == null ? "" : "<img class=\"avatar\" src=\"" + e(image) + "\" alt=\"\">")
      + "<div><h1>" + e(profile.name()) + "</h1><p class=\"muted\">@" + e(profile.username()) + "</p></div></header>"
      + (presentation == null || presentation.isBlank() ? "" : "<p class=\"about\">" + e(presentation) + "</p>")
      + "<nav class=\"actions\"><a class=\"primary\" href=\"" + e(resume.links().fullProfile())
      + "\">Ver perfil completo na Wint</a><a class=\"secondary\" href=\"" + e(resume.links().pdf())
      + "\">Baixar currículo em PDF</a></nav>"
      + section("Experiência", resume.experience(), PublicProfilePage::work)
      + section("Habilidades", resume.skills(), PublicProfilePage::skill)
      + section("Projetos", resume.projects(), PublicProfilePage::project)
      + "</main>";
  }

  private static <T> String section(String title, List<T> items, Function<T, String> render) {
    return items.isEmpty() ? "" : "<section><h2>" + title + "</h2>"
      + items.stream().map(render).collect(Collectors.joining()) + "</section>";
  }

  private static String work(WorkHistory.Entry work) {
    String occupations = work.occupations().isEmpty() ? ""
      : "<ul>" + work.occupations().stream().map(o -> "<li>" + e(o) + "</li>").collect(Collectors.joining()) + "</ul>";
    String tags = work.tags().isEmpty() ? "" : "<p class=\"tags\">" + e(String.join(" · ", work.tags())) + "</p>";
    return "<article><h3>" + e(work.role()) + " — " + e(work.localization()) + "</h3><p class=\"muted\">"
      + e(ResumeText.period(work)) + "</p>" + occupations + tags + "</article>";
  }

  private static String skill(SkillList.Entry skill) {
    return "<h3>" + e(skill.name()) + "</h3><p class=\"muted\">" + e(skill.description()) + "</p>";
  }

  private static String project(Portfolio.Entry project) {
    return "<p>" + e(project.name()) + " <span class=\"tags\">" + e(project.tag()) + "</span></p>";
  }

  private static String meta(String attribute, String key, String value) {
    return "<meta " + attribute + "=\"" + key + "\" content=\"" + e(value) + "\">";
  }

  private static String origin(Resume resume) {
    String page = resume.links().publicPage();
    return page.substring(0, page.indexOf("/u/"));
  }

  /** HTML-escapes user text, quotes included, so it is safe in content and in attribute values. */
  private static String e(String text) {
    return HtmlUtils.htmlEscape(text, "UTF-8");
  }
}
