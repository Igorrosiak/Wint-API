package com.wint.messaging.application;

import com.wint.messaging.domain.Message;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/** The first message to someone; it creates the conversation, or joins the one that exists. */
public record StartConversationRequest(
  @NotNull UUID recipientId,
  @NotBlank @Size(max = Message.MAX_LENGTH) String body
) {
}
