package com.wint.moderation.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BlockRepository extends JpaRepository<Block, UUID> {

  boolean existsByBlockerIdAndBlockedId(UUID blockerId, UUID blockedId);

  List<Block> findByBlockerIdAndIdLessThanOrderByIdDesc(UUID blockerId, UUID before, Limit limit);

  @Query(nativeQuery = true, value = """
    select blocked_id from blocks where blocker_id = :userId
    union
    select blocker_id from blocks where blocked_id = :userId""")
  List<UUID> findHiddenFrom(@Param("userId") UUID userId);

  @Query(nativeQuery = true, value = """
    select exists (select 1 from blocks where (blocker_id = :one and blocked_id = :other)
                                         or (blocker_id = :other and blocked_id = :one))""")
  boolean existsBetween(@Param("one") UUID one, @Param("other") UUID other);

  @Modifying
  @Query("delete from Block b where b.blockerId = :blockerId and b.blockedId = :blockedId")
  int unblock(@Param("blockerId") UUID blockerId, @Param("blockedId") UUID blockedId);
}
