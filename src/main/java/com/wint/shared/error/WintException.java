package com.wint.shared.error;

import java.util.Map;

/**
 * A domain error with a stable code. The message is the English text used in logs and as the
 * fallback; responses are localized from {@code messages/errors*.properties} under
 * {@code error.<code>}, and carry the code so clients can react to it.
 */
public abstract class WintException extends RuntimeException {

  private final String code;
  private final transient Map<String, Object> details;

  protected WintException(String code, String message) {
    this(code, message, Map.of());
  }

  protected WintException(String code, String message, Map<String, Object> details) {
    super(message);
    this.code = code;
    this.details = details;
  }

  /** Extra properties for the response, for clients that build their own message. */
  public Map<String, Object> getDetails() {
    return details;
  }

  public String getCode() {
    return code;
  }
}
