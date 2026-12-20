package com.wint.github.application;

import java.util.Optional;
import java.util.regex.Pattern;

/** Reads the GitHub login out of the link a member put on their profile. */
final class GitHubLogins {

  /** GitHub's own rule: 1 to 39 letters, digits or single hyphens, not starting with a hyphen. */
  private static final Pattern LINK = Pattern.compile(
    "^(?:https?://)?(?:www\\.)?github\\.com/([A-Za-z0-9](?:[A-Za-z0-9]|-(?=[A-Za-z0-9])){0,38})/?(?:[?#].*)?$",
    Pattern.CASE_INSENSITIVE);
  private static final Pattern BARE = Pattern.compile("^@?([A-Za-z0-9](?:[A-Za-z0-9]|-(?=[A-Za-z0-9])){0,38})$");

  private GitHubLogins() {
  }

  /** "https://github.com/ada", "github.com/ada/" and "ada" give "ada"; a repository URL or anything else gives none. */
  static Optional<String> of(String link) {
    String trimmed = link.strip();
    var url = LINK.matcher(trimmed);
    if (url.matches()) {
      return Optional.of(url.group(1));
    }
    var bare = BARE.matcher(trimmed);
    return bare.matches() ? Optional.of(bare.group(1)) : Optional.empty();
  }
}
