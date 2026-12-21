package com.wint.user.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

  @Column(nullable = false)
  private String name;

  @Column(nullable = false, unique = true)
  private String username;

  @Column(nullable = false, unique = true)
  private String email;

  @Column(name = "password", nullable = false)
  private String passwordHash;

  @Column(name = "birth_date")
  private LocalDate birthDate;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private Role role;

  @Column(length = 1000)
  private String presentation;

  @Embedded
  private SocialLinks links;

  /** Object-storage key of the profile photo; a new upload always gets a new key. */
  @Column(name = "avatar_key", length = 200)
  private @Nullable String avatarKey;

  /** When the owner proved they read this address; null until then. */
  @Column(name = "email_verified_at")
  private @Nullable Instant emailVerifiedAt;

  /** When the owner deactivated the account; signing in clears it. */
  @Column(name = "deactivated_at")
  private @Nullable Instant deactivatedAt;

  /** When a deactivated account is deleted for good; null unless its owner asked for that. */
  @Column(name = "deletion_due_at")
  private @Nullable Instant deletionDueAt;

  @Column(name = "suspended_at")
  private @Nullable Instant suspendedAt;

  /** When the suspension ends by itself; null while suspended means until a moderator lifts it. */
  @Column(name = "suspended_until")
  private @Nullable Instant suspendedUntil;

  public static User register(String name, String username, String email, String passwordHash, LocalDate birthDate) {
    User user = new User();
    user.name = name;
    user.username = username;
    user.email = email.toLowerCase(Locale.ROOT);
    user.passwordHash = passwordHash;
    user.birthDate = birthDate;
    user.role = Role.USER;
    user.links = SocialLinks.empty();
    return user;
  }

  public void updateProfile(String name, String presentation, SocialLinks links) {
    this.name = name;
    this.presentation = presentation;
    this.links = links;
  }

  public void changePassword(String passwordHash) {
    this.passwordHash = passwordHash;
  }

  public void deactivate(Instant now) {
    deactivatedAt = now;
  }

  /** Out of sight now, deleted once {@code dueAt} comes. */
  public void scheduleDeletion(Instant now, Instant dueAt) {
    deactivate(now);
    deletionDueAt = dueAt;
  }

  /** Undoes a deactivation and calls off a scheduled deletion. */
  public void reactivate() {
    deactivatedAt = null;
    deletionDueAt = null;
  }

  public boolean isDueForDeletion(Instant now) {
    return deletionDueAt != null && !now.isBefore(deletionDueAt);
  }

  /** Replaces any suspension already in force. */
  public void suspend(Instant now, @Nullable Instant until) {
    suspendedAt = now;
    suspendedUntil = until;
  }

  public void reinstate() {
    suspendedAt = null;
    suspendedUntil = null;
  }

  public boolean isSuspended(Instant now) {
    return suspendedAt != null && (suspendedUntil == null || now.isBefore(suspendedUntil));
  }

  /** Whether others can see and reach this account. */
  public boolean isActive(Instant now) {
    return deactivatedAt == null && !isSuspended(now);
  }

  public boolean isEmailVerified() {
    return emailVerifiedAt != null;
  }

  /** Idempotent: the first verification is the one remembered. */
  public void markEmailVerified(Instant now) {
    if (emailVerifiedAt == null) {
      emailVerifiedAt = now;
    }
  }

  /** Returns the key of the photo being replaced, if any, so its object can be deleted. */
  public Optional<String> changeAvatar(@Nullable String newKey) {
    Optional<String> previous = Optional.ofNullable(avatarKey);
    avatarKey = newKey;
    return previous;
  }

  public SocialLinks getLinks() {
    return links == null ? SocialLinks.empty() : links;
  }
}
