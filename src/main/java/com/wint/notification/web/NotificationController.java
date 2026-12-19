package com.wint.notification.web;

import com.wint.notification.application.LiveNotification;
import com.wint.notification.application.LivePost;
import com.wint.notification.application.NotificationService;
import com.wint.notification.application.NotificationView;
import com.wint.notification.application.UnreadCount;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.security.CurrentUserId;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class NotificationController {

  private final NotificationService notifications;
  private final SseLiveEvents live;

  @GetMapping("/notifications")
  CursorPage<NotificationView> inbox(@CurrentUserId UUID currentUserId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return notifications.inbox(currentUserId, CursorRequest.of(cursor, limit));
  }

  @GetMapping("/notifications/unread-count")
  UnreadCount unread(@CurrentUserId UUID currentUserId) {
    return notifications.unread(currentUserId);
  }

  @PutMapping("/notifications/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void markAllRead(@CurrentUserId UUID currentUserId) {
    notifications.markAllRead(currentUserId);
  }

  @Operation(
    summary = "Live events (Server-Sent Events)",
    description = """
      Events: "ready" when connected, "notification" (LiveNotification), "post" (LivePost: someone \
      you follow published), "read" (UnreadCount: notifications were read in another tab). The \
      stream ends after 15 minutes, the access token's lifetime: reconnect with a fresh token.""")
  @ApiResponse(responseCode = "200", content = @Content(mediaType = MediaType.TEXT_EVENT_STREAM_VALUE,
    schema = @Schema(oneOf = {LiveNotification.class, LivePost.class, UnreadCount.class})))
  @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  SseEmitter stream(@CurrentUserId UUID currentUserId) {
    return live.connect(currentUserId);
  }
}
