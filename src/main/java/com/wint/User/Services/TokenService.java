package com.wint.User.Services;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTCreationException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.wint.User.Entitys.User;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import com.wint.User.Repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

  @Value("${api.security.token.secret}")
  private String secret;

  @Value("${api.security.token.expiration}")
  private Integer tokenExpires;

  @Value("${api.security.refresh-token.expiration}")
  private Integer refreshTokenExpires;

  public String generateAccessToken(User user) {
    return generateJwt(user, tokenExpires, "access");
  }

  public String generateRefreshToken(User user) {
    return generateJwt(user, refreshTokenExpires, "refresh");
  }

  public String generateJwt(User user, Integer expiresInHours, String type) {
    try {
      Algorithm algorithm = Algorithm.HMAC256(secret);
      return JWT
        .create()
        .withIssuer("wint-api")
        .withSubject(user.getEmail())
        .withExpiresAt(genExpirationDate(expiresInHours))
        .withClaim("type", type)
        .sign(algorithm);
    } catch (JWTCreationException exception) {
      throw new RuntimeException("Error while generating token", exception);
    }
  }

  public String validateToken(String token) {
    try {
      Algorithm algorithm = Algorithm.HMAC256(secret);
      return JWT
        .require(algorithm)
        .withIssuer("wint-api")
        .build()
        .verify(token)
        .getSubject();
    } catch (JWTVerificationException exception) {
      return "Invalid or Expired Token";
    }
  }

  public DecodedJWT decodeToken(String token) {
    try {
      Algorithm algorithm = Algorithm.HMAC256(secret);
      return JWT.require(algorithm).withIssuer("wint-api").build().verify(token);
    } catch (Exception e) {
      throw new RuntimeException("Invalid or Expired Token", e);
    }
  }

  private Instant genExpirationDate(Integer time) {
    return LocalDateTime.now().plusHours(time).toInstant(ZoneOffset.of("-03:00"));
  }
}
