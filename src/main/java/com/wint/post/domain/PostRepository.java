package com.wint.post.domain;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, UUID> {

  List<Post> findByIdLessThanOrderByIdDesc(UUID before, Limit limit);

  List<Post> findByAuthorIdNotInAndIdLessThanOrderByIdDesc(Collection<UUID> hiddenAuthorIds, UUID before,
    Limit limit);

  List<Post> findByAuthorIdAndIdLessThanOrderByIdDesc(UUID authorId, UUID before, Limit limit);

  List<Post> findByAuthorIdInAndIdLessThanOrderByIdDesc(Collection<UUID> authorIds, UUID before, Limit limit);

  /** Idempotent: returns 0 when the user already liked the post. */
  @Modifying
  @Query(nativeQuery = true, value = """
    insert into post_likes (post_id, user_id) values (:postId, :userId) on conflict do nothing
    """)
  int like(@Param("postId") UUID postId, @Param("userId") UUID userId);

  @Modifying
  @Query(nativeQuery = true, value = "delete from post_likes where post_id = :postId and user_id = :userId")
  int unlike(@Param("postId") UUID postId, @Param("userId") UUID userId);

  @Query(nativeQuery = true, value = "select post_id from post_likes where user_id = :userId and post_id in (:postIds)")
  List<UUID> findLikedAmong(@Param("userId") UUID userId, @Param("postIds") Collection<UUID> postIds);

  @Query(nativeQuery = true, value = "select like_count from posts where id = :postId")
  int countLikes(@Param("postId") UUID postId);
}
