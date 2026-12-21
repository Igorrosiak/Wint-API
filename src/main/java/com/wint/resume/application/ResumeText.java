package com.wint.resume.application;

import com.wint.work.WorkHistory;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Wording shared by the PDF and the public page, in Portuguese like the app. */
public final class ResumeText {

  private static final DateTimeFormatter MONTH =
    DateTimeFormatter.ofPattern("MMM yyyy", Locale.forLanguageTag("pt-BR"));

  private ResumeText() {
  }

  /** "jan. 2022 — atual". */
  public static String period(WorkHistory.Entry work) {
    String end = work.endDate() == null ? "atual" : month(work.endDate());
    return month(work.startDate()) + " — " + end;
  }

  /** A one-line summary for link previews: the presentation, or what the profile holds. */
  public static String summary(Resume resume, int maxLength) {
    String presentation = resume.profile().presentation();
    String text = presentation != null && !presentation.isBlank()
      ? presentation.strip().replaceAll("\\s+", " ")
      : "Perfil profissional de %s na Wint: %d experiências, %d habilidades e %d projetos.".formatted(
        resume.profile().name(), resume.experience().size(), resume.skills().size(), resume.projects().size());
    return text.length() <= maxLength ? text : text.substring(0, maxLength - 1).stripTrailing() + "…";
  }

  private static String month(LocalDate date) {
    return MONTH.format(date);
  }
}
