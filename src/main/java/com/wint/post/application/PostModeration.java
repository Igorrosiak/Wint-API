package com.wint.post.application;

import com.wint.moderation.ContentHidden;
import com.wint.moderation.ContentRemoved;
import com.wint.moderation.ContentReports;
import com.wint.moderation.ReportRequest;
import com.wint.moderation.ReportTarget;
import com.wint.moderation.ReportedContent;
import com.wint.post.domain.Comment;
import com.wint.post.domain.CommentRepository;
import com.wint.post.domain.Post;
import com.wint.post.domain.PostRepository;
import com.wint.shared.error.NotFoundException;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Posts and comments as moderation sees them: reported with a copy of their text, then hidden, shown or removed. */
@Service
@Transactional
@RequiredArgsConstructor
public class PostModeration {

  private final PostRepository posts;
  private final CommentRepository comments;
  private final ContentReports reports;
  private final Clock clock;

  public void reportPost(UUID postId, UUID reporterId, ReportRequest request) {
    Post post = posts.findById(postId).orElseThrow(() -> NotFoundException.of("Post", postId));
    reports.file(reporterId, new ReportedContent(ReportTarget.POST, postId, post.getAuthorId(), post.getContent()),
      request);
  }

  public void reportComment(UUID commentId, UUID reporterId, ReportRequest request) {
    Comment comment = comments.findById(commentId).orElseThrow(() -> NotFoundException.of("Comment", commentId));
    var content = new ReportedContent(ReportTarget.COMMENT, commentId, comment.getAuthorId(), comment.getContent());
    reports.file(reporterId, content, request);
  }

  @ApplicationModuleListener
  void on(ContentHidden event) {
    if (event.type() == ReportTarget.POST) {
      posts.findById(event.id()).ifPresent(post -> post.setHidden(event.hidden(), clock.instant()));
    } else if (event.type() == ReportTarget.COMMENT) {
      comments.findById(event.id()).ifPresent(comment -> comment.setHidden(event.hidden(), clock.instant()));
    }
  }

  /** Idempotent: the content may already be gone, deleted by its author or by an earlier delivery. */
  @ApplicationModuleListener
  void on(ContentRemoved event) {
    if (event.type() == ReportTarget.POST) {
      posts.deleteById(event.id());
    } else if (event.type() == ReportTarget.COMMENT) {
      comments.deleteById(event.id());
    }
  }
}
