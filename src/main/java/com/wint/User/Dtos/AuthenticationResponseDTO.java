package com.wint.User.Dtos;

public record AuthenticationResponseDTO(String accessToken, String refreshToken, UserResponseDTO user) {}
