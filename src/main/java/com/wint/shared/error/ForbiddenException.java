package com.wint.shared.error;

import java.util.Map;

public class ForbiddenException extends WintException {

  public ForbiddenException(String code, String message) {
    super(code, message);
  }

  public ForbiddenException(String code, String message, Map<String, Object> details) {
    super(code, message, details);
  }
}
