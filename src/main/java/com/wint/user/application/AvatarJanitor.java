package com.wint.user.application;

import com.wint.shared.storage.ObjectStorage;
import com.wint.shared.storage.StorageUnavailableException;
import com.wint.user.domain.UserRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Deletes photo objects no profile points at: left behind when deleting a replaced photo failed,
 * or when an upload was stored but its transaction rolled back.
 *
 * <p>Objects younger than {@link #GRACE} are never touched, so an upload still on its way to
 * the database is safe. The job is idempotent: if several instances run it, they only repeat work.
 */
@Slf4j
@Component
public class AvatarJanitor {

  static final Duration GRACE = Duration.ofHours(24);
  private static final int BATCH = 500;

  private final ObjectStorage storage;
  private final UserRepository users;
  private final Clock clock;
  private final Counter deleted;

  AvatarJanitor(ObjectStorage storage, UserRepository users, Clock clock, MeterRegistry meters) {
    this.storage = storage;
    this.users = users;
    this.clock = clock;
    this.deleted = meters.counter("wint.avatars.orphans.deleted");
  }

  @Scheduled(cron = "${wint.storage.orphan-cleanup-cron:0 30 4 * * *}")
  void deleteOrphans() {
    try {
      int count = deleteOrphansOlderThan(GRACE);
      log.info("Deleted {} unreferenced photos", count);
    } catch (StorageUnavailableException ex) {
      log.warn("Photo cleanup skipped: storage unavailable", ex);
    }
  }

  /** Returns how many objects were deleted. Visible for tests, which cannot wait a day. */
  public int deleteOrphansOlderThan(Duration grace) {
    Instant cutoff = clock.instant().minus(grace);
    List<String> batch = new ArrayList<>();
    int[] count = {0};
    storage.forEach(AvatarService.PREFIX, object -> {
      if (object.lastModified().isBefore(cutoff)) {
        batch.add(object.key());
      }
      if (batch.size() == BATCH) {
        count[0] += deleteUnreferenced(batch);
      }
    });
    return count[0] + deleteUnreferenced(batch);
  }

  private int deleteUnreferenced(List<String> keys) {
    if (keys.isEmpty()) {
      return 0;
    }
    Set<String> referenced = users.findAvatarKeysIn(keys);
    List<String> orphans = keys.stream().filter(key -> !referenced.contains(key)).toList();
    orphans.forEach(storage::delete);
    deleted.increment(orphans.size());
    keys.clear();
    return orphans.size();
  }
}
