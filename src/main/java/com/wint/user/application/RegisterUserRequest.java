package com.wint.user.application;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record RegisterUserRequest(
  @NotBlank @Size(max = 120) String name,
  @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_.-]{3,30}$", message = "{user.username.pattern}")
  String username,
  @NotBlank @Email @Size(max = 255) String email,
  @NotBlank @Size(min = 8, max = 72) String password,
  @Past LocalDate birthDate
) {
}
