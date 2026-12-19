package com.wint.shared.error;

public class ForbiddenException extends WintException {

  public ForbiddenException(String code, String message) {
    super(code, message);
  }
}
