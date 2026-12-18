package com.wint.shared.pagination;

public class InvalidCursorException extends RuntimeException {

  InvalidCursorException() {
    super("The cursor is invalid; use the nextCursor value of a previous page");
  }
}
