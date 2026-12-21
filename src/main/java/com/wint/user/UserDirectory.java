package com.wint.user;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Public API of the user module. An account that is deactivated or suspended is <em>inactive</em>:
 * unless a method says otherwise, it is left out as if it did not exist, so callers hide it
 * without knowing why (ADR-0016).
 */
public interface UserDirectory {

  boolean exists(UUID userId);

  /** The owner's own account, inactive or not. */
  UserAccount getAccount(UUID userId);

  /** For signing in, inactive or not: {@link AccountAccess} decides who gets in. */
  UserCredentials getCredentials(UUID userId);

  /** Whether the user confirmed their email address; unknown users are not verified. */
  boolean isEmailVerified(UUID userId);

  /** Those of {@code userIds} that are active and confirmed their email address. */
  Set<UUID> findVerifiedAmong(Collection<UUID> userIds);

  /** For signing in, inactive or not, like {@link #getCredentials}. */
  Optional<UserCredentials> findCredentialsByEmail(String email);

  Map<UUID, UserSummary> findSummaries(Collection<UUID> userIds);

  /** Inactive accounts included: for moderators, who must see whom they are deciding about. */
  Map<UUID, UserSummary> findSummariesOfAnyStatus(Collection<UUID> userIds);

  /** The users with these usernames, case ignored; unknown usernames are left out. */
  List<UserSummary> findByUsernames(Collection<String> usernames);

  /** What anyone may see of the member with this username, case ignored. */
  Optional<PublicProfile> findPublicProfile(String username);

  /** The most recently registered users, newest first. */
  List<UserSummary> findNewest(int limit);
}
