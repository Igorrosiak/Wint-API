package com.wint.shared.error;

/** A request that is well-formed but breaks a domain rule (HTTP 422). */
public class BusinessRuleException extends RuntimeException {

  public BusinessRuleException(String message) {
    super(message);
  }
}
