package com.wint.post.application;

import com.wint.network.FollowGraph;
import com.wint.post.PostLiked;
import com.wint.post.PostPublished;
import com.wint.post.domain.Post;
import com.wint.post.domain.PostRepository;
import com.wint.shared.error.ForbiddenException;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PostService {

  private final PostRepository posts;
  private final PostViews views;
  private final FollowGraph followGraph;
  private final Clock clock;
  private final ApplicationEventPublisher events;
  private final Counter published;
  private final Counter likes;
  private final Authors authors;
  private final Readers readers;
  private final Mentions mentions;

  public PostService(PostRepository posts, PostViews views, FollowGraph followGraph, Clock clock,
    ApplicationEventPublisher events, MeterRegistry meters, Authors authors, Readers readers, Mentions mentions) {
    this.events = events;
    this.mentions = mentions;
    this.authors = authors;
    this.readers = readers;
    this.posts = posts;
    this.views = views;
    this.followGraph = followGraph;
    this.clock = clock;
    this.published = meters.counter("wint.posts.published");
    this.likes = meters.counter("wint.posts.likes");
  }

  public PostView publish(UUID authorId, PostRequest request) {
    authors.requireVerified(authorId);
    Post post = posts.save(Post.publish(authorId, request.content().strip()));
    published.increment();
    events.publishEvent(new PostPublished(post.getId(), authorId));
    mentions.announce(post.getId(), null, authorId, post.getContent());
    return views.of(post, authorId);
  }

  @Transactional(readOnly = true)
  public PostView get(UUID id, @Nullable UUID readerId) {
    Post post = load(id);
    if (readers.hiddenAuthors(readerId).contains(post.getAuthorId())) {
      throw NotFoundException.of("Post", id);
    }
    return views.of(post, readerId);
  }

  public PostView edit(UUID id, UUID currentUserId, PostRequest request) {
    Post post = loadAuthored(id, currentUserId);
    post.edit(request.content().strip(), clock.instant());
    // Everyone mentioned is announced again; the notifier tells each person once per post.
    mentions.announce(post.getId(), null, currentUserId, post.getContent());
    return views.of(post, currentUserId);
  }

  public void delete(UUID id, UUID currentUserId) {
    posts.delete(loadAuthored(id, currentUserId));
  }

  /**
   * Posts by the people the reader follows, and the reader's own, newest first. Built on read
   * (fan-out on read); see ADR-0005 for when to switch to precomputed timelines.
   */
  @Transactional(readOnly = true)
  public CursorPage<PostView> feed(UUID readerId, CursorRequest page) {
    List<UUID> authors = new ArrayList<>(followGraph.followingIds(readerId));
    // Blocking removes follows asynchronously; until then, the block still hides the posts.
    authors.removeAll(readers.hiddenAuthors(readerId));
    authors.add(readerId);
    var rows = posts.findByAuthorIdInAndIdLessThanOrderByIdDesc(authors, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Post::getId, found -> views.of(found, readerId));
  }

  /** Everyone's posts, newest first: discovery for readers who follow few people. */
  @Transactional(readOnly = true)
  public CursorPage<PostView> explore(@Nullable UUID readerId, CursorRequest page) {
    Set<UUID> hidden = readers.hiddenAuthors(readerId);
    var rows = hidden.isEmpty()
      ? posts.findByIdLessThanOrderByIdDesc(page.before(), page.fetchSize())
      : posts.findByAuthorIdNotInAndIdLessThanOrderByIdDesc(hidden, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Post::getId, found -> views.of(found, readerId));
  }

  @Transactional(readOnly = true)
  public CursorPage<PostView> byAuthor(UUID authorId, @Nullable UUID readerId, CursorRequest page) {
    if (readers.hiddenAuthors(readerId).contains(authorId)) {
      return CursorPage.of(List.of(), page, Post::getId, found -> List.of());
    }
    var rows = posts.findByAuthorIdAndIdLessThanOrderByIdDesc(authorId, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Post::getId, found -> views.of(found, readerId));
  }

  /** Idempotent, like {@link #unlike}: the client may retry or double-tap safely. */
  public LikeState like(UUID postId, UUID userId) {
    Post post = load(postId);
    readers.requireVisible(post, userId);
    readers.requireNotBlocked(userId, post.getAuthorId());
    if (posts.like(postId, userId) > 0) {
      likes.increment();
      events.publishEvent(new PostLiked(postId, post.getAuthorId(), userId, Excerpts.of(post.getContent())));
    }
    return new LikeState(postId, posts.countLikes(postId), true);
  }

  public LikeState unlike(UUID postId, UUID userId) {
    requireExists(postId);
    posts.unlike(postId, userId);
    return new LikeState(postId, posts.countLikes(postId), false);
  }

  private void requireExists(UUID postId) {
    if (!posts.existsById(postId)) {
      throw NotFoundException.of("Post", postId);
    }
  }

  private Post load(UUID id) {
    return posts.findById(id).orElseThrow(() -> NotFoundException.of("Post", id));
  }

  private Post loadAuthored(UUID id, UUID currentUserId) {
    Post post = load(id);
    if (!post.isAuthoredBy(currentUserId)) {
      throw new ForbiddenException("post.change-forbidden", "Only the author can change a post");
    }
    return post;
  }
}
