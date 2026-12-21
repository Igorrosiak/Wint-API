package com.wint.user.application;

import jakarta.validation.constraints.NotBlank;

/** The account's current password, asked again before closing the account. */
public record PasswordConfirmation(@NotBlank String password) {
}
