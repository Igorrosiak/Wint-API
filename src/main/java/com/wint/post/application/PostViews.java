package com.wint.post.application;

import com.wint.post.domain.Comment;
import com.wint.post.domain.Post;
import com.wint.post.domain.PostRepository;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** Turns posts and comments into views with two batched lookups per page, never one per row. */
@Component
@RequiredArgsConstructor
class PostViews {

  private final PostRepository posts;
  private final UserDirectory users;

  List<PostView> of(List<Post> page, @Nullable UUID readerId) {
    if (page.isEmpty()) {
      return List.of();
    }
    Map<UUID, UserSummary> authors = users.findSummaries(page.stream().map(Post::getAuthorId).toList());
    Set<UUID> liked = readerId == null
      ? Set.of()
      : new HashSet<>(posts.findLikedAmong(readerId, page.stream().map(Post::getId).toList()));
    return page.stream().map(post -> view(post, authors.get(post.getAuthorId()), liked.contains(post.getId())))
      .toList();
  }

  PostView of(Post post, @Nullable UUID readerId) {
    return of(List.of(post), readerId).getFirst();
  }

  List<CommentView> ofComments(List<Comment> page) {
    Map<UUID, UserSummary> authors = users.findSummaries(page.stream().map(Comment::getAuthorId).toList());
    return page.stream().map(comment -> new CommentView(
      comment.getId(), comment.getPostId(), authors.get(comment.getAuthorId()),
      comment.getContent(), comment.getCreatedAt()
    )).toList();
  }

  private static PostView view(Post post, UserSummary author, boolean likedByMe) {
    return new PostView(
      post.getId(), author, post.getContent(), post.getCreatedAt(), post.getEditedAt(),
      post.getLikeCount(), post.getCommentCount(), likedByMe
    );
  }
}
