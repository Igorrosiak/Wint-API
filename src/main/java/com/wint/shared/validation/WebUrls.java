package com.wint.shared.validation;

/**
 * Patterns for {@code @URL(regexp = ...)}. On its own the constraint accepts any protocol Java
 * knows, {@code file:} and {@code jar:} included, and these values end up as links and images.
 */
public final class WebUrls {

  /** Links people click. */
  public static final String HTTP = "^https?://.+";

  /** Images: the front end's content security policy loads them over https only. */
  public static final String HTTPS = "^https://.+";

  private WebUrls() {
  }
}
