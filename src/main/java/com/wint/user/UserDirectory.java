package com.wint.user;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Public API of the user module. */
public interface UserDirectory {

  boolean exists(UUID userId);

  UserAccount getAccount(UUID userId);

  UserCredentials getCredentials(UUID userId);

  Optional<UserCredentials> findCredentialsByEmail(String email);

  Map<UUID, UserSummary> findSummaries(Collection<UUID> userIds);
}
