package com.wint.shared.error;

import java.util.Locale;

public class NotFoundException extends WintException {

  public NotFoundException(String code, String message) {
    super(code, message);
  }

  /** Code {@code not-found.<resource>}; the id goes to the logs only. */
  public static NotFoundException of(String resource, Object id) {
    String code = "not-found." + resource.toLowerCase(Locale.ROOT);
    return new NotFoundException(code, "%s %s was not found".formatted(resource, id));
  }
}
