package com.wint.shared.pagination;

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Limit;

/**
 * Keyset pagination over UUIDv7 ids, which sort by creation time: "newest first" is
 * {@code id < before ORDER BY id DESC}, an index range scan however deep the page.
 */
public record CursorRequest(UUID before, int limit) {

  public static final int DEFAULT_LIMIT = 20;
  public static final int MAX_LIMIT = 50;

  /** Sorts after every UUIDv7, so the first page needs no special query. */
  private static final UUID END = new UUID(-1L, -1L);

  public static CursorRequest of(@Nullable String cursor, @Nullable Integer limit) {
    UUID before = cursor == null || cursor.isBlank() ? END : Cursors.decode(cursor);
    int size = limit == null ? DEFAULT_LIMIT : Math.clamp(limit, 1, MAX_LIMIT);
    return new CursorRequest(before, size);
  }

  /** One row more than the page, to know whether there is a next page. */
  public Limit fetchSize() {
    return Limit.of(limit + 1);
  }
}
