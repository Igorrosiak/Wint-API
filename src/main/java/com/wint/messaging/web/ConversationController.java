package com.wint.messaging.web;

import com.wint.messaging.application.ConversationView;
import com.wint.messaging.application.MessageView;
import com.wint.messaging.application.MessagingService;
import com.wint.messaging.application.ReadReceiptRequest;
import com.wint.messaging.application.SendMessageRequest;
import com.wint.messaging.application.StartConversationRequest;
import com.wint.messaging.application.UnreadConversations;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.security.CurrentUserId;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Writes go over REST (validation, rate limits, errors); the WebSocket delivers them live. */
@RestController
@RequestMapping("/api/v1/conversations")
@RequiredArgsConstructor
class ConversationController {

  private final MessagingService messaging;

  @GetMapping
  CursorPage<ConversationView> inbox(@CurrentUserId UUID userId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return messaging.inbox(userId, CursorRequest.of(cursor, limit));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  MessageView start(@CurrentUserId UUID userId, @RequestBody @Valid StartConversationRequest request) {
    return messaging.start(userId, request);
  }

  @GetMapping("/unread-count")
  UnreadConversations unread(@CurrentUserId UUID userId) {
    return messaging.unread(userId);
  }

  /** 404 when the two never talked: the client then offers to start. */
  @GetMapping("/with/{otherId}")
  ConversationView with(@CurrentUserId UUID userId, @PathVariable UUID otherId) {
    return messaging.with(userId, otherId).orElseThrow(() -> NotFoundException.of("Conversation", otherId));
  }

  @GetMapping("/{id}")
  ConversationView conversation(@CurrentUserId UUID userId, @PathVariable UUID id) {
    return messaging.conversation(userId, id);
  }

  @GetMapping("/{id}/messages")
  CursorPage<MessageView> history(@CurrentUserId UUID userId, @PathVariable UUID id,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return messaging.history(userId, id, CursorRequest.of(cursor, limit));
  }

  @PostMapping("/{id}/messages")
  @ResponseStatus(HttpStatus.CREATED)
  MessageView reply(@CurrentUserId UUID userId, @PathVariable UUID id, @RequestBody @Valid SendMessageRequest request) {
    return messaging.reply(userId, id, request);
  }

  @PutMapping("/{id}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void markRead(@CurrentUserId UUID userId, @PathVariable UUID id, @RequestBody @Valid ReadReceiptRequest request) {
    messaging.markRead(userId, id, request);
  }
}
