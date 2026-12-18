package com.wint.shared.pagination;

import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.UUID;

/** Opaque, URL-safe cursor tokens, so clients never depend on what a cursor contains. */
final class Cursors {

  private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
  private static final int UUID_BYTES = 16;

  private Cursors() {
  }

  static String encode(UUID id) {
    return ENCODER.encodeToString(ByteBuffer.allocate(UUID_BYTES)
      .putLong(id.getMostSignificantBits()).putLong(id.getLeastSignificantBits()).array());
  }

  static UUID decode(String cursor) {
    try {
      byte[] bytes = DECODER.decode(cursor);
      if (bytes.length != UUID_BYTES) {
        throw new InvalidCursorException();
      }
      ByteBuffer buffer = ByteBuffer.wrap(bytes);
      return new UUID(buffer.getLong(), buffer.getLong());
    } catch (IllegalArgumentException ex) {
      throw new InvalidCursorException();
    }
  }
}
