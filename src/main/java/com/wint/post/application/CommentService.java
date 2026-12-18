package com.wint.post.application;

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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CommentService {

  private final CommentRepository comments;
  private final PostRepository posts;
  private final PostViews views;
  private final Counter created;

  public CommentService(CommentRepository comments, PostRepository posts, PostViews views, MeterRegistry meters) {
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
    requirePost(postId);
    Comment comment = comments.save(Comment.write(postId, authorId, request.content().strip()));
    created.increment();
    return views.ofComments(List.of(comment)).getFirst();
  }

  /** The comment's author can delete it, and so can the author of the post it is on. */
  public void delete(UUID commentId, UUID currentUserId) {
    Comment comment = comments.findById(commentId)
      .orElseThrow(() -> NotFoundException.of("Comment", commentId));
    boolean ownsPost = posts.findById(comment.getPostId()).map(post -> post.isAuthoredBy(currentUserId))
      .orElse(false);
    if (!comment.isAuthoredBy(currentUserId) && !ownsPost) {
      throw new ForbiddenException("Only the comment's author or the post's author can delete it");
    }
    comments.delete(comment);
  }

  private void requirePost(UUID postId) {
    if (!posts.existsById(postId)) {
      throw NotFoundException.of("Post", postId);
    }
  }
}
