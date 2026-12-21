package com.wint.post.domain;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the {@code @mentions} and {@code #hashtags} out of user-written text. The front end
 * highlights them with the same rules (see {@code src/shared/lib/tokens.ts} there): a change here
 * must be mirrored there, or links and notifications disagree.
 */
public final class PostText {

  /** More than this is spam, not conversation: the rest are kept as plain text. */
  public static final int MAX_MENTIONS = 10;
  public static final int MAX_HASHTAGS = 10;
  public static final int MAX_HASHTAG_LENGTH = 50;

  /** A username (3 to 30 of {@code A-Z a-z 0-9 _ . -}) not glued to a word, so emails don't count. */
  private static final Pattern MENTION = Pattern.compile("(?<![A-Za-z0-9_.@-])@([A-Za-z0-9_.-]{3,30})");

  /** A letter, then letters, digits or underscores; not inside a word, an URL fragment or an HTML entity. */
  private static final Pattern HASHTAG =
    Pattern.compile("(?<![\\p{L}\\p{N}_#&/])#(\\p{L}[\\p{L}\\p{N}_]{0," + (MAX_HASHTAG_LENGTH - 1) + "})");

  private static final Pattern TRAILING_PUNCTUATION = Pattern.compile("[.-]+$");

  private PostText() {
  }

  /** The mentioned usernames, lowercased, in order of appearance, without repeats. */
  public static Set<String> mentions(String text) {
    Set<String> usernames = new LinkedHashSet<>();
    Matcher matcher = MENTION.matcher(text);
    while (matcher.find() && usernames.size() < MAX_MENTIONS) {
      // "Thanks @ada." mentions ada: a sentence's full stop is not part of the name.
      String username = TRAILING_PUNCTUATION.matcher(matcher.group(1)).replaceAll("");
      if (username.length() >= 3) {
        usernames.add(username.toLowerCase(Locale.ROOT));
      }
    }
    return usernames;
  }

  /** The hashtags, normalized (see {@link #normalizeHashtag}), in order of appearance, without repeats. */
  public static Set<String> hashtags(String text) {
    Set<String> tags = new LinkedHashSet<>();
    Matcher matcher = HASHTAG.matcher(Normalizer.normalize(text, Normalizer.Form.NFC));
    while (matcher.find() && tags.size() < MAX_HASHTAGS) {
      tags.add(matcher.group(1).toLowerCase(Locale.ROOT));
    }
    return tags;
  }

  /**
   * The stored form of a tag typed by a reader, with or without its {@code #}: composed Unicode,
   * lowercased, so {@code #Java} and {@code #java} are one tag. Empty when it is not a valid tag.
   */
  public static Optional<String> normalizeHashtag(String tag) {
    String candidate = tag.startsWith("#") ? tag : "#" + tag;
    Matcher matcher = HASHTAG.matcher(Normalizer.normalize(candidate, Normalizer.Form.NFC));
    return matcher.matches() ? Optional.of(matcher.group(1).toLowerCase(Locale.ROOT)) : Optional.empty();
  }
}
