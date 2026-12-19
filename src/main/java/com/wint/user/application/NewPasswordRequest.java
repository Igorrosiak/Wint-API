package com.wint.user.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Sets a new password with the token from a reset email, without knowing the current one. */
public record NewPasswordRequest(
  @NotBlank String token,
  @NotBlank @Size(min = 8, max = 72) String newPassword
) {
}
