package com.wint.shared.error;

/** A dependency outside Wint (GitHub, say) failed: the request may succeed later. Answered with 503. */
public class UnavailableException extends WintException {

  public UnavailableException(String code, String message) {
    super(code, message);
  }
}
