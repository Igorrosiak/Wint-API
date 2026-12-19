package com.wint.shared.error;

/**
 * A domain error with a stable code. The message is the English text used in logs and as the
 * fallback; responses are localized from {@code messages/errors*.properties} under
 * {@code error.<code>}, and carry the code so clients can react to it.
 */
public abstract class WintException extends RuntimeException {

  private final String code;

  protected WintException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String getCode() {
    return code;
  }
}
