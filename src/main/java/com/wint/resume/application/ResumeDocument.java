package com.wint.resume.application;

/** Renders a résumé as a PDF. Implemented in infrastructure. */
public interface ResumeDocument {

  byte[] pdf(Resume resume);
}
