package com.wint.messaging.application;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Everything up to and including {@code messageId} has been read. */
public record ReadReceiptRequest(@NotNull UUID messageId) {
}
