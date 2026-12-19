package com.wint.user.application;

import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.ConflictException;
import com.wint.shared.error.NotFoundException;
import com.wint.user.PasswordChanged;
import com.wint.user.UserAccount;
import com.wint.user.domain.User;
import com.wint.user.domain.UserRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class UserService {

  private final UserRepository users;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher events;
  private final AvatarCleanup avatarCleanup;
  private final AccountEmailService accountEmails;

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
      .map(UserViews::profile)
      .orElseThrow(() -> NotFoundException.of("User", username));
  }

  @Transactional(readOnly = true)
  public Page<UserProfile> search(String query, Pageable pageable) {
    return users.search(query == null ? "" : query.trim(), pageable).map(UserViews::profile);
  }

  public UserAccount updateProfile(UUID userId, UpdateProfileRequest request) {
    User user = load(userId);
    var links = request.links() == null ? null : request.links().toView();
    user.updateProfile(request.name(), request.presentation(), UserViews.toDomain(links));
    return UserViews.account(user);
  }

  public void changePassword(UUID userId, ChangePasswordRequest request) {
    User user = load(userId);
    if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
      throw new BusinessRuleException("user.password-incorrect", "Current password is incorrect");
    }
    user.changePassword(passwordEncoder.encode(request.newPassword()));
    events.publishEvent(new PasswordChanged(userId));
  }

  public void delete(UUID userId) {
    User user = load(userId);
    users.delete(user);
    if (user.getAvatarKey() != null) {
      avatarCleanup.deleteAfterCommit(user.getAvatarKey());
    }
  }

  User load(UUID userId) {
    return users.findById(userId).orElseThrow(() -> NotFoundException.of("User", userId));
  }
}
