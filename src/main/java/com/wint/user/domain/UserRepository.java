package com.wint.user.domain;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {

  Optional<User> findByEmailIgnoreCase(String email);

  Optional<User> findByUsernameIgnoreCase(String username);

  boolean existsByEmailIgnoreCase(String email);

  boolean existsByUsernameIgnoreCase(String username);

  /** {@link User#isActive} in JPQL, for the queries that page over everyone. */
  String ACTIVE = "u.deactivatedAt is null and (u.suspendedAt is null or u.suspendedUntil <= :now)";

  @Query("select u from User u where " + ACTIVE + " order by u.createdAt desc")
  List<User> findNewestActive(@Param("now") Instant now, Limit limit);

  /** {@code query} is part of a LIKE pattern: escape its wildcards with a backslash. */
  @Query("select u from User u where " + ACTIVE + """
     and (lower(u.name) like lower(concat('%', :query, '%')) escape '\\'
       or lower(u.username) like lower(concat('%', :query, '%')) escape '\\')
    """)
  Page<User> searchActive(@Param("query") String query, @Param("now") Instant now, Pageable pageable);

  @Query("""
    select u from User u
    where u.suspendedAt is not null and (u.suspendedUntil is null or u.suspendedUntil > :now) and u.id < :before
    order by u.id desc
    """)
  List<User> findSuspended(@Param("now") Instant now, @Param("before") UUID before, Limit limit);

  @Query("select u.id from User u where u.deletionDueAt <= :now order by u.deletionDueAt")
  List<UUID> findDueForDeletion(@Param("now") Instant now, Limit limit);

  @Query("select u from User u where lower(u.username) in :usernames")
  List<User> findByUsernamesIgnoreCase(@Param("usernames") Collection<String> lowercaseUsernames);

  @Query("select u.avatarKey from User u where u.avatarKey in :keys")
  Set<String> findAvatarKeysIn(@Param("keys") Collection<String> keys);
}
