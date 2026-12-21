package com.wint.resume.web;

import com.wint.resume.application.ResumeService;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * The public link a member shares: plain server-rendered HTML, so link previews (which run no
 * JavaScript) read its Open Graph tags, and anyone can read the résumé without the app.
 */
@RestController
@RequiredArgsConstructor
class PublicProfileController {

  /** Inline styles only, no scripts, no forms, never framed; images from anywhere over HTTPS or same origin. */
  static final String POLICY = "default-src 'none'; style-src 'unsafe-inline'; img-src 'self' https: data:; "
    + "base-uri 'none'; form-action 'none'; frame-ancestors 'none'";

  private final ResumeService resumes;

  @GetMapping(path = "/u/{username}", produces = MediaType.TEXT_HTML_VALUE)
  ResponseEntity<String> page(@PathVariable String username) {
    return resumes.find(username)
      .map(resume -> ResponseEntity.ok()
        .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
        .header("Content-Security-Policy", POLICY)
        .contentType(new MediaType(MediaType.TEXT_HTML, java.nio.charset.StandardCharsets.UTF_8))
        .body(PublicProfilePage.of(resume)))
      .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
        .header("Content-Security-Policy", POLICY)
        .contentType(new MediaType(MediaType.TEXT_HTML, java.nio.charset.StandardCharsets.UTF_8))
        .body(PublicProfilePage.notFound(username)));
  }
}
