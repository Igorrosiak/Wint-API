package com.wint.post.application;

import com.wint.post.domain.Post;
import com.wint.post.domain.PostRepository;
import com.wint.post.domain.PostText;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class HashtagService {

  static final Duration TRENDING_WINDOW = Duration.ofDays(7);
  static final int TRENDING_SIZE = 10;

  private final PostRepository posts;
  private final PostViews views;
  private final Readers readers;
  private final Clock clock;

  /** A tag's posts, newest first. {@code #Java} and {@code java} name the same tag; an invalid tag has none. */
  public CursorPage<PostView> tagged(String tag, @Nullable UUID readerId, CursorRequest page) {
    Optional<String> normalized = PostText.normalizeHashtag(tag);
    if (normalized.isEmpty()) {
      return CursorPage.of(List.of(), page, Post::getId, found -> List.of());
    }
    Set<UUID> hidden = readers.hiddenAuthors(readerId);
    var rows = hidden.isEmpty()
      ? posts.findTagged(normalized.get(), page.before(), page.fetchSize())
      : posts.findTaggedExcept(normalized.get(), hidden, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Post::getId, found -> views.of(found, readerId));
  }

  /** The tags the most people used in the last week. */
  public List<TrendingTag> trending() {
    return posts.findTrending(clock.instant().minus(TRENDING_WINDOW), TRENDING_SIZE).stream()
      .map(row -> new TrendingTag(row.getTag(), row.getPeople(), row.getPosts()))
      .toList();
  }
}
