package com.wint.shared.error;

public class NotFoundException extends RuntimeException {

  public NotFoundException(String message) {
    super(message);
  }

  public static NotFoundException of(String resource, Object id) {
    return new NotFoundException("%s %s was not found".formatted(resource, id));
  }
}
