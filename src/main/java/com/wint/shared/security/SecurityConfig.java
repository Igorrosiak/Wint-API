package com.wint.shared.security;

import static org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher.pathPattern;

import com.wint.shared.error.ProblemResponseWriter;
import com.wint.shared.ratelimit.RateLimitFilter;
import jakarta.servlet.DispatcherType;
import java.time.Clock;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
class SecurityConfig {

  private static final String[] PUBLIC_DOCS = {
    "/actuator/health/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
    // Errors raised inside the filter chain (a CSRF 403, say) are rendered by /error; if it
    // required authentication, the client would see a misleading 401 instead.
    "/error",
  };

  /** Anyone may read profiles, posts, articles and media; a bearer token, when sent, personalizes them. */
  private static final String[] PUBLIC_READS = {
    "/api/v1/users/**", "/api/v1/blogs/**", "/api/v1/posts/**", "/api/v1/media/**", "/api/v1/hashtags/**",
  };

  private static final RequestMatcher LOGIN = pathPattern(HttpMethod.POST, "/api/v1/auth/login");
  private static final RequestMatcher REFRESH = pathPattern(HttpMethod.POST, "/api/v1/auth/refresh");
  private static final RequestMatcher LOGOUT = pathPattern(HttpMethod.POST, "/api/v1/auth/logout");

  /** The requests the browser authenticates by itself, with the refresh cookie. */
  private static final RequestMatcher COOKIE_AUTHENTICATED = new OrRequestMatcher(REFRESH, LOGOUT);

  /** The requests that issue a refresh cookie, and therefore a CSRF token next to it. */
  private static final RequestMatcher ISSUES_REFRESH_COOKIE = new OrRequestMatcher(LOGIN, REFRESH);

  /**
   * Bearer-token requests cannot be forged cross-site, since browsers never attach the
   * Authorization header by themselves. CSRF protection therefore covers exactly the requests
   * authenticated by the refresh cookie, with a double-submit token ({@code XSRF-TOKEN} cookie
   * echoed in the {@code X-XSRF-TOKEN} header).
   */
  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityProperties properties,
    ProblemResponseWriter problems, ObjectProvider<RateLimitFilter> rateLimitFilter) throws Exception {
    CookieCsrfTokenRepository csrfTokens = csrfTokenRepository(properties.refreshToken());
    var errors = new ProblemDetailsSecurityHandlers(problems);
    // After authentication, so per-user limits know who is calling.
    rateLimitFilter.ifAvailable(filter -> http.addFilterAfter(filter, BearerTokenAuthenticationFilter.class));
    return http
      .csrf(csrf -> csrf
        .spa()
        .csrfTokenRepository(csrfTokens)
        .requireCsrfProtectionMatcher(COOKIE_AUTHENTICATED))
      .addFilterAfter(new CsrfCookieIssuingFilter(csrfTokens, ISSUES_REFRESH_COOKIE), CsrfFilter.class)
      .cors(Customizer.withDefaults())
      .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
      .authorizeHttpRequests(authorize -> authorize
        // The async dispatch that ends a live stream re-enters the chain without the bearer token;
        // the request was authorized when it started.
        .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
        .requestMatchers(PUBLIC_DOCS).permitAll()
        .requestMatchers(HttpMethod.POST, "/api/v1/auth/**", "/api/v1/users").permitAll()
        .requestMatchers(HttpMethod.GET, "/api/v1/users/me/**").authenticated()
        .requestMatchers(HttpMethod.GET, PUBLIC_READS).permitAll()
        // The message socket's handshake: the first frame authenticates (ADR-0015).
        .requestMatchers(HttpMethod.GET, "/api/v1/ws").permitAll()
        // Public profile pages (ADR-0014), shared as links and read by link-preview crawlers.
        .requestMatchers(HttpMethod.GET, "/u/*").permitAll()
        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
        .anyRequest().authenticated())
      .exceptionHandling(handling -> handling.authenticationEntryPoint(errors).accessDeniedHandler(errors))
      .oauth2ResourceServer(server -> server
        .jwt(Customizer.withDefaults())
        .authenticationEntryPoint(errors)
        .accessDeniedHandler(errors))
      .build();
  }

  /** Readable by the SPA (that is the point of double-submit) and as long-lived as the refresh cookie. */
  private static CookieCsrfTokenRepository csrfTokenRepository(SecurityProperties.RefreshToken refreshToken) {
    CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
    repository.setCookiePath("/");
    repository.setCookieCustomizer(cookie -> cookie
      .secure(refreshToken.cookieSecure())
      .sameSite("Strict")
      .maxAge(refreshToken.ttl()));
    return repository;
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(SecurityProperties properties) {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(properties.allowedOrigins());
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-XSRF-TOKEN"));
    configuration.setAllowCredentials(true);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", configuration);
    return source;
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
  }

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
