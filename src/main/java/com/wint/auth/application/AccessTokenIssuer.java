package com.wint.auth.application;

import com.wint.shared.security.SecurityProperties;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AccessTokenIssuer {

  private final JwtEncoder encoder;
  private final SecurityProperties properties;
  private final Clock clock;

  String issue(UUID userId, String role) {
    Instant now = clock.instant();
    JwtClaimsSet claims = JwtClaimsSet.builder()
      .issuer(properties.jwt().issuer())
      .subject(userId.toString())
      .issuedAt(now)
      .expiresAt(now.plus(properties.jwt().accessTokenTtl()))
      .claim("roles", List.of(role))
      .build();
    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
    return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
  }
}
