package com.wint.user.domain;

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

  List<User> findAllByOrderByCreatedAtDesc(Limit limit);

  @Query("""
    select u from User u
    where lower(u.name) like lower(concat('%', :query, '%'))
       or lower(u.username) like lower(concat('%', :query, '%'))
    """)
  Page<User> search(@Param("query") String query, Pageable pageable);

  @Query("select u from User u where lower(u.username) in :usernames")
  List<User> findByUsernamesIgnoreCase(@Param("usernames") Collection<String> lowercaseUsernames);

  @Query("select u.avatarKey from User u where u.avatarKey in :keys")
  Set<String> findAvatarKeysIn(@Param("keys") Collection<String> keys);
}
