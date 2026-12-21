package com.wint.user.application;

import com.wint.user.PublicProfile;
import com.wint.user.UserAccount;
import com.wint.user.UserCredentials;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import com.wint.user.domain.User;
import com.wint.user.domain.UserRepository;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
class UserDirectoryService implements UserDirectory {

  private final UserRepository users;
  private final UserService userService;
  private final Clock clock;

  @Override
  public boolean exists(UUID userId) {
    return users.findById(userId).filter(this::isActive).isPresent();
  }

  @Override
  public UserAccount getAccount(UUID userId) {
    return UserViews.account(userService.load(userId));
  }

  @Override
  public UserCredentials getCredentials(UUID userId) {
    return credentials(userService.load(userId));
  }

  @Override
  public boolean isEmailVerified(UUID userId) {
    return users.findById(userId).map(User::isEmailVerified).orElse(false);
  }

  @Override
  public Set<UUID> findVerifiedAmong(Collection<UUID> userIds) {
    return users.findAllById(userIds).stream().filter(this::isActive).filter(User::isEmailVerified).map(User::getId)
      .collect(Collectors.toSet());
  }

  @Override
  public Optional<UserCredentials> findCredentialsByEmail(String email) {
    return users.findByEmailIgnoreCase(email).map(UserDirectoryService::credentials);
  }

  @Override
  public Map<UUID, UserSummary> findSummaries(Collection<UUID> userIds) {
    return byId(users.findAllById(userIds).stream().filter(this::isActive));
  }

  @Override
  public Map<UUID, UserSummary> findSummariesOfAnyStatus(Collection<UUID> userIds) {
    return byId(users.findAllById(userIds).stream());
  }

  @Override
  public List<UserSummary> findByUsernames(Collection<String> usernames) {
    if (usernames.isEmpty()) {
      return List.of();
    }
    var lowercase = usernames.stream().map(name -> name.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
    return users.findByUsernamesIgnoreCase(lowercase).stream().filter(this::isActive).map(UserViews::summary).toList();
  }

  @Override
  public Optional<PublicProfile> findPublicProfile(String username) {
    return users.findByUsernameIgnoreCase(username).filter(this::isActive).map(UserViews::profile)
      .map(p -> new PublicProfile(p.id(), p.name(), p.username(), p.presentation(), p.links(), p.avatarUrl()));
  }

  @Override
  public List<UserSummary> findNewest(int limit) {
    return users.findNewestActive(clock.instant(), Limit.of(limit)).stream().map(UserViews::summary).toList();
  }

  private boolean isActive(User user) {
    return user.isActive(clock.instant());
  }

  private static Map<UUID, UserSummary> byId(Stream<User> found) {
    return found.map(UserViews::summary).collect(Collectors.toMap(UserSummary::id, Function.identity()));
  }

  private static UserCredentials credentials(User user) {
    return new UserCredentials(user.getId(), user.getPasswordHash(), user.getRole().name());
  }
}
