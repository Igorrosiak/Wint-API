package com.wint.post.application;

/** A short, single-line preview of user text, for notifications. */
final class Excerpts {

  static final int MAX_LENGTH = 100;

  private Excerpts() {
  }

  static String of(String text) {
    String line = text.strip().replaceAll("\\s+", " ");
    return line.length() <= MAX_LENGTH ? line : line.substring(0, MAX_LENGTH - 1).stripTrailing() + "…";
  }
}
