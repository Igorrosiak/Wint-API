package com.wint.messaging.application;

import com.wint.messaging.domain.Message;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(@NotBlank @Size(max = Message.MAX_LENGTH) String body) {
}
