package com.wint.auth.application;

import com.wint.user.UserAccount;
import java.time.Duration;

/** Result of a login or refresh: the access token for the body, the refresh token for a cookie. */
public record AuthSession(
  String accessToken,
  Duration accessTokenTtl,
  String refreshToken,
  Duration refreshTokenTtl,
  UserAccount user
) {
}
