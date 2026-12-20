package com.wint.user;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Public API of the user module. */
public interface UserDirectory {

  boolean exists(UUID userId);

  UserAccount getAccount(UUID userId);

  UserCredentials getCredentials(UUID userId);

  /** Whether the user confirmed their email address; unknown users are not verified. */
  boolean isEmailVerified(UUID userId);

  Optional<UserCredentials> findCredentialsByEmail(String email);

  Map<UUID, UserSummary> findSummaries(Collection<UUID> userIds);

  /** The users with these usernames, case ignored; unknown usernames are left out. */
  List<UserSummary> findByUsernames(Collection<String> usernames);

  /** What anyone may see of the member with this username, case ignored. */
  Optional<PublicProfile> findPublicProfile(String username);

  /** The most recently registered users, newest first. */
  List<UserSummary> findNewest(int limit);
}
