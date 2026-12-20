package com.wint.resume.web;

import com.wint.resume.application.ResumeService;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class ResumeController {

  private final ResumeService resumes;

  /** The member's résumé as a PDF download. Public, like the profile it is built from. */
  @GetMapping(path = "/api/v1/users/{username}/resume.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
  ResponseEntity<byte[]> pdf(@PathVariable String username) {
    byte[] pdf = resumes.pdf(username);
    String filename = "curriculo-" + username.toLowerCase(java.util.Locale.ROOT) + ".pdf";
    return ResponseEntity.ok()
      .contentType(MediaType.APPLICATION_PDF)
      .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
      .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
      .body(pdf);
  }
}
