package com.wint.shared.storage;

import java.time.Instant;
import java.util.Optional;
import java.util.function.Consumer;

/** Binary objects (uploaded media) kept outside the database, addressed by key. */
public interface ObjectStorage {

  void put(String key, byte[] content, String contentType);

  Optional<StoredObject> get(String key);

  void delete(String key);

  /** Visits every object whose key starts with {@code prefix}, page by page. */
  void forEach(String prefix, Consumer<ObjectSummary> action);

  record StoredObject(byte[] content, String contentType) {
  }

  record ObjectSummary(String key, Instant lastModified) {
  }
}
