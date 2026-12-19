package com.wint.shared.error;

public class UnauthorizedException extends WintException {

  public UnauthorizedException(String code, String message) {
    super(code, message);
  }
}
