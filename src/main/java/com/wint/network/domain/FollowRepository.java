package com.wint.network.domain;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FollowRepository extends JpaRepository<Follow, UUID> {

  boolean existsByFollowerIdAndFolloweeId(UUID followerId, UUID followeeId);

  /** Idempotent: returns 0 when the follow already exists, also when two requests arrive together. */
  @Modifying
  @Query(nativeQuery = true, value = """
    insert into follows (id, follower_id, followee_id) values (:id, :followerId, :followeeId)
    on conflict on constraint uq_follows_pair do nothing""")
  int insertOnce(@Param("id") UUID id, @Param("followerId") UUID followerId, @Param("followeeId") UUID followeeId);

  @Modifying
  @Query("delete from Follow f where f.followerId = :followerId and f.followeeId = :followeeId")
  int unfollow(@Param("followerId") UUID followerId, @Param("followeeId") UUID followeeId);

  long countByFolloweeId(UUID followeeId);

  long countByFollowerId(UUID followerId);

  @Query("select f.followerId from Follow f where f.followeeId = :followeeId and f.followerId in :candidates")
  List<UUID> findFollowersAmong(@Param("followeeId") UUID followeeId, @Param("candidates") Collection<UUID> candidates);

  @Query("select f.followeeId from Follow f where f.followerId = :followerId")
  List<UUID> findFolloweeIds(@Param("followerId") UUID followerId);

  List<Follow> findByFolloweeIdAndIdLessThanOrderByIdDesc(UUID followeeId, UUID before, Limit limit);

  List<Follow> findByFollowerIdAndIdLessThanOrderByIdDesc(UUID followerId, UUID before, Limit limit);

  /**
   * Who to follow: users followed by the people {@code userId} follows rank first ("friends of
   * friends"), then the most followed overall. Excludes the user and whoever they already follow.
   */
  @Query(nativeQuery = true, value = """
    select f.followee_id
    from follows f
    left join follows mine on mine.follower_id = :userId and mine.followee_id = f.follower_id
    where f.followee_id <> :userId
      and not exists (select 1 from follows x where x.follower_id = :userId and x.followee_id = f.followee_id)
    group by f.followee_id
    order by count(mine.id) desc, count(*) desc
    limit :limit
    """)
  List<UUID> suggestFor(@Param("userId") UUID userId, @Param("limit") int limit);
}
