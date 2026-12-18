package com.wint.shared.pagination;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/**
 * One page of a keyset-paginated list. {@code nextCursor} is opaque to clients: send it back as
 * {@code cursor} to get the following page; it is {@code null} on the last page.
 */
public record CursorPage<T>(List<T> items, @Nullable String nextCursor) {

  /**
   * Builds a page from rows fetched with {@link CursorRequest#fetchSize()} (one extra row, which
   * only tells whether another page exists).
   */
  public static <R, T> CursorPage<T> of(List<R> rows, CursorRequest request, Function<R, UUID> idOf,
    Function<List<R>, List<T>> toItems) {
    boolean hasMore = rows.size() > request.limit();
    List<R> page = hasMore ? rows.subList(0, request.limit()) : rows;
    String next = hasMore ? Cursors.encode(idOf.apply(page.getLast())) : null;
    return new CursorPage<>(toItems.apply(page), next);
  }
}
