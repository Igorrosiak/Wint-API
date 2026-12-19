package com.wint.post.application;

import com.wint.post.PostCommented;
import com.wint.post.domain.Comment;
import com.wint.post.domain.CommentRepository;
import com.wint.post.domain.PostRepository;
import com.wint.shared.error.ForbiddenException;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CommentService {

  private final CommentRepository comments;
  private final PostRepository posts;
  private final PostViews views;
  private final ApplicationEventPublisher events;
  private final Counter created;
  private final Authors authors;

  public CommentService(CommentRepository comments, PostRepository posts, PostViews views,
    ApplicationEventPublisher events, MeterRegistry meters, Authors authors) {
    this.events = events;
    this.authors = authors;
    this.comments = comments;
    this.posts = posts;
    this.views = views;
    this.created = meters.counter("wint.comments.created");
  }

  @Transactional(readOnly = true)
  public CursorPage<CommentView> list(UUID postId, CursorRequest page) {
    requirePost(postId);
    var rows = comments.findByPostIdAndIdLessThanOrderByIdDesc(postId, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Comment::getId, views::ofComments);
  }

  public CommentView add(UUID postId, UUID authorId, CommentRequest request) {
    authors.requireVerified(authorId);
    UUID postAuthorId = posts.findById(postId).orElseThrow(() -> NotFoundException.of("Post", postId)).getAuthorId();
    Comment comment = comments.save(Comment.write(postId, authorId, request.content().strip()));
    created.increment();
    events.publishEvent(
      new PostCommented(comment.getId(), postId, postAuthorId, authorId, Excerpts.of(comment.getContent()))
    );
    return views.ofComments(List.of(comment)).getFirst();
  }

  /** The comment's author can delete it, and so can the author of the post it is on. */
  public void delete(UUID commentId, UUID currentUserId) {
    Comment comment = comments.findById(commentId)
      .orElseThrow(() -> NotFoundException.of("Comment", commentId));
    boolean ownsPost = posts.findById(comment.getPostId()).map(post -> post.isAuthoredBy(currentUserId))
      .orElse(false);
    if (!comment.isAuthoredBy(currentUserId) && !ownsPost) {
      throw new ForbiddenException("comment.delete-forbidden",
        "Only the comment's author or the post's author can delete it");
    }
    comments.delete(comment);
  }

  private void requirePost(UUID postId) {
    if (!posts.existsById(postId)) {
      throw NotFoundException.of("Post", postId);
    }
  }
}
