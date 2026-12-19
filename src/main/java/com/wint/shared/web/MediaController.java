package com.wint.shared.web;

import com.wint.shared.error.NotFoundException;
import com.wint.shared.storage.ObjectStorage;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Serves public media from object storage. Keys are never reused (a new upload gets a new key),
 * so responses are cacheable forever by browsers and CDNs.
 */
@RestController
@RequiredArgsConstructor
class MediaController {

  private static final String PUBLIC_PREFIX = "avatars/";

  private final ObjectStorage storage;

  @GetMapping("/api/v1/media/{*key}")
  ResponseEntity<byte[]> get(@PathVariable String key) {
    String objectKey = key.startsWith("/") ? key.substring(1) : key;
    if (!objectKey.startsWith(PUBLIC_PREFIX) || objectKey.contains("..")) {
      throw new NotFoundException("not-found.media", "Media " + objectKey + " was not found");
    }
    var object = storage.get(objectKey)
      .orElseThrow(() -> new NotFoundException("not-found.media", "Media " + objectKey + " was not found"));
    return ResponseEntity.ok()
      .contentType(MediaType.parseMediaType(object.contentType()))
      .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
      .body(object.content());
  }
}
