package com.wint.shared.error;

import java.util.UUID;

public final class Ownership {

  private Ownership() {
  }

  public static void require(UUID ownerId, UUID currentUserId) {
    if (!ownerId.equals(currentUserId)) {
      throw new ForbiddenException("You can only change resources you own");
    }
  }
}
