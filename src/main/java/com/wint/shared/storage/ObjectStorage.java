package com.wint.shared.storage;

import java.util.Optional;

/** Binary objects (uploaded media) kept outside the database, addressed by key. */
public interface ObjectStorage {

  void put(String key, byte[] content, String contentType);

  Optional<StoredObject> get(String key);

  void delete(String key);

  record StoredObject(byte[] content, String contentType) {
  }
}
