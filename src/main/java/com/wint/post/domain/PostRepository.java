package com.wint.post.domain;

import java.time.Instant;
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

  @Query("select p from Post p join p.hashtags tag where tag = :tag and p.id < :before order by p.id desc")
  List<Post> findTagged(@Param("tag") String tag, @Param("before") UUID before, Limit limit);

  @Query("""
    select p from Post p join p.hashtags tag
    where tag = :tag and p.authorId not in :hidden and p.id < :before order by p.id desc
    """)
  List<Post> findTaggedExcept(@Param("tag") String tag, @Param("hidden") Collection<UUID> hiddenAuthorIds,
    @Param("before") UUID before, Limit limit);

  /**
   * The tags the most people used since a moment. Ranked by distinct authors before posts, so one
   * account posting the same tag fifty times does not make it trend.
   */
  @Query(nativeQuery = true, value = """
    select h.tag as tag, count(distinct p.author_id) as people, count(*) as posts
    from post_hashtags h join posts p on p.id = h.post_id
    where h.created_at > :since and p.hidden_at is null
    group by h.tag
    order by people desc, posts desc, h.tag
    limit :limit
    """)
  List<TagCount> findTrending(@Param("since") Instant since, @Param("limit") int limit);

  interface TagCount {
    String getTag();

    long getPeople();

    long getPosts();
  }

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
