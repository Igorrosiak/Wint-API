package com.wint.user.application;

import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.ConflictException;
import com.wint.shared.error.NotFoundException;
import com.wint.user.PasswordChanged;
import com.wint.user.UserAccount;
import com.wint.user.domain.User;
import com.wint.user.domain.UserRepository;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class UserService {

  private static final int MAX_SEARCH_SIZE = 50;
  /** The id breaks ties, so people who share a name never repeat or vanish between pages. */
  private static final Sort BY_NAME = Sort.by("name", "id");

  private final UserRepository users;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher events;
  private final AccountEmailService accountEmails;
  private final Clock clock;

  public UserAccount register(RegisterUserRequest request) {
    if (users.existsByEmailIgnoreCase(request.email())) {
      throw new ConflictException("user.email-taken", "Email is already registered");
    }
    if (users.existsByUsernameIgnoreCase(request.username())) {
      throw new ConflictException("user.username-taken", "Username is already taken");
    }
    User user = User.register(
      request.name(), request.username(), request.email(),
      passwordEncoder.encode(request.password()), request.birthDate()
    );
    users.save(user);
    accountEmails.sendVerification(user);
    return UserViews.account(user);
  }

  @Transactional(readOnly = true)
  public UserProfile getProfile(String username) {
    return users.findByUsernameIgnoreCase(username)
      .filter(user -> user.isActive(clock.instant()))
      .map(UserViews::profile)
      .orElseThrow(() -> NotFoundException.of("User", username));
  }

  @Transactional(readOnly = true)
  public Page<UserProfile> search(String query, int page, int size) {
    var request = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_SEARCH_SIZE), BY_NAME);
    return users.searchActive(literal(query.trim()), clock.instant(), request).map(UserViews::profile);
  }

  /** What people type is text to look for, not a LIKE pattern: "a_b" must not match "axb". */
  private static String literal(String text) {
    return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }

  public UserAccount updateProfile(UUID userId, UpdateProfileRequest request) {
    User user = load(userId);
    var links = request.links() == null ? null : request.links().toView();
    user.updateProfile(request.name(), request.presentation(), UserViews.toDomain(links));
    return UserViews.account(user);
  }

  public void changePassword(UUID userId, ChangePasswordRequest request) {
    User user = load(userId);
    requirePassword(user, request.currentPassword());
    user.changePassword(passwordEncoder.encode(request.newPassword()));
    events.publishEvent(new PasswordChanged(userId));
  }

  /** Asked again before a change that a stolen session must not be able to make. */
  void requirePassword(User user, String password) {
    if (!passwordEncoder.matches(password, user.getPasswordHash())) {
      throw new BusinessRuleException("user.password-incorrect", "Current password is incorrect");
    }
  }

  User load(UUID userId) {
    return users.findById(userId).orElseThrow(() -> NotFoundException.of("User", userId));
  }
}
