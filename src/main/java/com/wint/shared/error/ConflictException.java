package com.wint.shared.error;

public class ConflictException extends WintException {

  public ConflictException(String code, String message) {
    super(code, message);
  }
}
