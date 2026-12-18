package com.wint.User.Dtos;

import jakarta.validation.constraints.NotNull;

public record UserRequestDTO(
  @NotNull String name,
  @NotNull String username,
  @NotNull String email,
  @NotNull String password,
  String presentation,
  String githubLink,
  String linkedinLink,
  String instagramLink,
  String facebookLink,
  String twitterLink
) {}
