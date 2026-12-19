package com.wint.shared.persistence;

import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Time-ordered UUIDs (RFC 9562, version 7) for rows inserted without Hibernate, so they sort like
 * every other id in the schema and work with keyset pagination.
 */
public final class UuidV7 {

  private UuidV7() {
  }

  public static UUID next(Clock clock) {
    ThreadLocalRandom random = ThreadLocalRandom.current();
    long msb = (clock.millis() << 16) | 0x7000L | (random.nextLong() & 0x0FFFL);
    long lsb = (random.nextLong() & 0x3FFF_FFFF_FFFF_FFFFL) | 0x8000_0000_0000_0000L;
    return new UUID(msb, lsb);
  }
}
