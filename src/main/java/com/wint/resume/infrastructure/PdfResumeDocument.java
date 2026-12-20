package com.wint.resume.infrastructure;

import com.wint.curriculum.Portfolio;
import com.wint.resume.application.Resume;
import com.wint.resume.application.ResumeDocument;
import com.wint.resume.application.ResumeText;
import com.wint.skill.SkillList;
import com.wint.user.SocialLinksView;
import com.wint.work.WorkHistory;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Component;

/** The résumé as one or more A4 pages: header, about, experience, skills, projects, and where to find more. */
@Component
class PdfResumeDocument implements ResumeDocument {

  private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  private final Clock clock;

  PdfResumeDocument(Clock clock) {
    this.clock = clock;
  }

  @Override
  public byte[] pdf(Resume resume) {
    var profile = resume.profile();
    try (PdfCanvas canvas = new PdfCanvas("Currículo de " + profile.name(), profile.name())) {
      canvas.text(profile.name(), 24, true, PdfCanvas.INK, 0);
      canvas.text(contactLine(resume), 10, false, PdfCanvas.MUTED, 0);
      if (profile.presentation() != null && !profile.presentation().isBlank()) {
        canvas.heading("Sobre");
        canvas.text(profile.presentation(), 10.5f, false, PdfCanvas.INK, 0);
      }
      experience(canvas, resume.experience());
      skills(canvas, resume.skills());
      projects(canvas, resume.projects());
      canvas.gap(18);
      String generated = DAY.format(LocalDate.now(clock));
      canvas.text("Gerado pela Wint em %s · %s".formatted(generated, resume.links().publicPage()),
        8, false, PdfCanvas.MUTED, 0);
      return canvas.toBytes();
    } catch (IOException ex) {
      throw new UncheckedIOException("Could not render the résumé", ex);
    }
  }

  private static String contactLine(Resume resume) {
    SocialLinksView links = resume.profile().links();
    List<String> parts = new ArrayList<>(List.of("@" + resume.profile().username(), resume.links().fullProfile()));
    Stream.of(links.github(), links.linkedin()).filter(link -> link != null && !link.isBlank()).forEach(parts::add);
    return String.join("  ·  ", parts);
  }

  private static void experience(PdfCanvas canvas, List<WorkHistory.Entry> experience) throws IOException {
    if (experience.isEmpty()) {
      return;
    }
    canvas.heading("Experiência");
    for (WorkHistory.Entry work : experience) {
      canvas.text(work.role() + " — " + work.localization(), 11.5f, true, PdfCanvas.INK, 0);
      canvas.text(ResumeText.period(work), 9.5f, false, PdfCanvas.MUTED, 0);
      for (String occupation : work.occupations()) {
        canvas.text("•  " + occupation, 10, false, PdfCanvas.INK, 8);
      }
      if (!work.tags().isEmpty()) {
        canvas.text(String.join(" · ", work.tags()), 9, false, PdfCanvas.BRAND, 8);
      }
      canvas.gap(6);
    }
  }

  private static void skills(PdfCanvas canvas, List<SkillList.Entry> skills) throws IOException {
    if (skills.isEmpty()) {
      return;
    }
    canvas.heading("Habilidades");
    for (SkillList.Entry skill : skills) {
      canvas.text(skill.name(), 10.5f, true, PdfCanvas.INK, 0);
      canvas.text(skill.description(), 10, false, PdfCanvas.MUTED, 8);
    }
  }

  private static void projects(PdfCanvas canvas, List<Portfolio.Entry> projects) throws IOException {
    if (projects.isEmpty()) {
      return;
    }
    canvas.heading("Projetos");
    for (Portfolio.Entry project : projects) {
      canvas.text("•  " + project.name() + "  (" + project.tag() + ")", 10.5f, false, PdfCanvas.INK, 0);
    }
  }
}
