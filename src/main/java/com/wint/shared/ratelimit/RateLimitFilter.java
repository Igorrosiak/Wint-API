package com.wint.shared.ratelimit;

import com.wint.shared.error.ProblemResponseWriter;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Applies the configured token buckets. Bucket state lives in PostgreSQL, so every instance of the
 * API enforces the same limit; a rejected request gets 429 with {@code Retry-After}.
 */
public final class RateLimitFilter extends OncePerRequestFilter {

  private final List<CompiledRule> rules;
  private final ProxyManager<String> buckets;
  private final ProblemResponseWriter problems;

  RateLimitFilter(RateLimitProperties properties, ProxyManager<String> buckets, ProblemResponseWriter problems) {
    this.rules = properties.rules().stream().map(CompiledRule::of).toList();
    this.buckets = buckets;
    this.problems = problems;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
    throws ServletException, IOException {
    for (CompiledRule rule : rules) {
      if (rule.matcher().matches(request)) {
        ConsumptionProbe probe = buckets.getProxy(rule.bucketKey(request), rule::configuration)
          .tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
          reject(request, response, probe);
          return;
        }
        response.setHeader("RateLimit-Remaining", Long.toString(probe.getRemainingTokens()));
      }
    }
    chain.doFilter(request, response);
  }

  private void reject(HttpServletRequest request, HttpServletResponse response, ConsumptionProbe probe)
    throws IOException {
    long retryAfter = Math.max(1, Duration.ofNanos(probe.getNanosToWaitForRefill()).toSeconds());
    response.setHeader("Retry-After", Long.toString(retryAfter));
    problems.write(request, response, HttpStatus.TOO_MANY_REQUESTS, "rate-limited",
      "Too many requests. Try again in " + retryAfter + " seconds");
  }

  private record CompiledRule(RateLimitProperties.Rule rule, RequestMatcher matcher) {

    static CompiledRule of(RateLimitProperties.Rule rule) {
      var matcher = rule.method() == null
        ? PathPatternRequestMatcher.pathPattern(rule.path())
        : PathPatternRequestMatcher.pathPattern(HttpMethod.valueOf(rule.method()), rule.path());
      return new CompiledRule(rule, matcher);
    }

    BucketConfiguration configuration() {
      return BucketConfiguration.builder()
        .addLimit(Bandwidth.builder().capacity(rule.capacity()).refillGreedy(rule.capacity(), rule.period()).build())
        .build();
    }

    String bucketKey(HttpServletRequest request) {
      Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
      if (rule.keyOrDefault() == RateLimitProperties.Key.USER && authentication instanceof JwtAuthenticationToken jwt) {
        return rule.name() + ":user:" + jwt.getName();
      }
      return rule.name() + ":ip:" + request.getRemoteAddr();
    }
  }
}
