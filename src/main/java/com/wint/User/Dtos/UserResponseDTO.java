package com.wint.User.Dtos;

import jakarta.validation.constraints.NotNull;

public record UserResponseDTO(
		@NotNull String name,
		@NotNull String username,
		@NotNull String email,
		String presentation,
		String githubLink,
		String linkedinLink,
		String instagramLink,
		String facebookLink,
		String twitterLink
) {
}
