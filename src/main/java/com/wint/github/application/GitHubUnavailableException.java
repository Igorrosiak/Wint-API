package com.wint.github.application;

public class GitHubUnavailableException extends RuntimeException {

  public GitHubUnavailableException(String message, @org.jspecify.annotations.Nullable Throwable cause) {
    super(message, cause);
  }
}
