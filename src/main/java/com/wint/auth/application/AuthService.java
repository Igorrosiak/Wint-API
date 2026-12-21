package com.wint.auth.application;

import com.wint.shared.error.UnauthorizedException;
import com.wint.shared.security.SecurityProperties;
import com.wint.user.AccountAccess;
import com.wint.user.UserCredentials;
import com.wint.user.UserDirectory;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class AuthService {

  private final UserDirectory users;
  private final AccountAccess access;
  private final PasswordEncoder passwordEncoder;
  private final AccessTokenIssuer accessTokens;
  private final RefreshTokenService refreshTokens;
  private final SecurityProperties properties;

  /** Hash checked when the email is unknown, so both paths cost one password verification. */
  private volatile String dummyHash;

  public AuthSession login(LoginRequest request) {
    UserCredentials credentials = users.findCredentialsByEmail(request.email()).orElse(null);
    String hash = credentials == null ? dummyHash() : credentials.passwordHash();
    boolean matches = passwordEncoder.matches(request.password(), hash);
    if (credentials == null || !matches) {
      throw new UnauthorizedException("auth.bad-credentials", "Invalid email or password");
    }
    // Only now: whether an account is suspended is told to its owner, not to whoever has the email.
    access.enter(credentials.userId());
    return sessionFor(credentials, refreshTokens.issueNewFamily(credentials.userId()));
  }

  @Transactional(noRollbackFor = UnauthorizedException.class)
  public AuthSession refresh(String refreshToken) {
    if (refreshToken == null || refreshToken.isBlank()) {
      throw new UnauthorizedException("auth.refresh-missing", "Missing refresh token");
    }
    RefreshTokenService.Issued rotated = refreshTokens.rotate(refreshToken);
    access.requireActive(rotated.userId());
    return sessionFor(users.getCredentials(rotated.userId()), rotated);
  }

  public void logout(String refreshToken) {
    if (refreshToken != null && !refreshToken.isBlank()) {
      refreshTokens.revokeFamilyOf(refreshToken);
    }
  }

  private String dummyHash() {
    if (dummyHash == null) {
      dummyHash = passwordEncoder.encode("timing-equalizer");
    }
    return dummyHash;
  }

  private AuthSession sessionFor(UserCredentials credentials, RefreshTokenService.Issued refresh) {
    return new AuthSession(
      accessTokens.issue(credentials.userId(), credentials.role()),
      properties.jwt().accessTokenTtl(),
      refresh.rawToken(),
      properties.refreshToken().ttl(),
      users.getAccount(credentials.userId())
    );
  }
}
