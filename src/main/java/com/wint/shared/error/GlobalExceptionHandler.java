package com.wint.shared.error;

import com.wint.shared.pagination.InvalidCursorException;
import com.wint.shared.storage.StorageUnavailableException;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Maps domain exceptions to RFC 9457 Problem Details responses. */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(NotFoundException.class)
  ProblemDetail handleNotFound(NotFoundException ex) {
    return problem(HttpStatus.NOT_FOUND, "not-found", ex.getMessage());
  }

  @ExceptionHandler(ForbiddenException.class)
  ProblemDetail handleForbidden(ForbiddenException ex) {
    return problem(HttpStatus.FORBIDDEN, "forbidden", ex.getMessage());
  }

  @ExceptionHandler(UnauthorizedException.class)
  ProblemDetail handleUnauthorized(UnauthorizedException ex) {
    return problem(HttpStatus.UNAUTHORIZED, "unauthorized", ex.getMessage());
  }

  @ExceptionHandler(ConflictException.class)
  ProblemDetail handleConflict(ConflictException ex) {
    return problem(HttpStatus.CONFLICT, "conflict", ex.getMessage());
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ProblemDetail handleIntegrity(DataIntegrityViolationException ex) {
    return problem(HttpStatus.CONFLICT, "conflict", "The request conflicts with existing data");
  }

  @ExceptionHandler(InvalidCursorException.class)
  ProblemDetail handleInvalidCursor(InvalidCursorException ex) {
    return problem(HttpStatus.BAD_REQUEST, "invalid-cursor", ex.getMessage());
  }

  @ExceptionHandler(BusinessRuleException.class)
  ProblemDetail handleBusinessRule(BusinessRuleException ex) {
    return problem(HttpStatus.UNPROCESSABLE_CONTENT, "business-rule", ex.getMessage());
  }

  @ExceptionHandler(StorageUnavailableException.class)
  ProblemDetail handleStorageUnavailable(StorageUnavailableException ex) {
    LOG.warn("Object storage failure", ex);
    return problem(
      HttpStatus.SERVICE_UNAVAILABLE, "storage-unavailable", "Media storage is unavailable, try again later"
    );
  }

  /** Left to Spring Security, which answers 401/403 with its own Problem Details handlers. */
  @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
  void rethrowSecurityException(RuntimeException ex) {
    throw ex;
  }

  /**
   * Anything unexpected becomes a bare 500: logged in full here, never described to the client
   * (no message, no stack trace, whatever the error page settings are).
   */
  @ExceptionHandler(Exception.class)
  ProblemDetail handleUnexpected(Exception ex) {
    LOG.error("Unhandled exception", ex);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal", "Something went wrong on our side");
  }

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
    MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request
  ) {
    ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "validation", "The request has invalid fields");
    Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
      .collect(Collectors.toMap(FieldError::getField, this::messageOf, (first, second) -> first));
    body.setProperty("errors", errors);
    return ResponseEntity.badRequest().body(body);
  }

  private String messageOf(FieldError error) {
    return error.getDefaultMessage() == null ? "is invalid" : error.getDefaultMessage();
  }

  private ProblemDetail problem(HttpStatus status, String type, String detail) {
    return Problems.of(status, type, detail);
  }
}
