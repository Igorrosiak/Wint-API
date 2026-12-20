package com.wint.user.domain;

public enum Role {
  USER,
  /** Moderates reports (/api/v1/admin/**). Granted directly in the database, never through the API. */
  ADMIN
}
