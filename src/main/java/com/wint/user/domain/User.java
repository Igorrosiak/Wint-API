package com.wint.user.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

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

  public SocialLinks getLinks() {
    return links == null ? SocialLinks.empty() : links;
  }
}
