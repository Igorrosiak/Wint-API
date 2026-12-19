package com.wint.user.application;

import com.wint.shared.storage.ObjectStorage;
import com.wint.shared.storage.StorageUnavailableException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Deletes a photo object once the database no longer references it (after commit). The change is
 * already saved by then, so a storage failure only leaves an unreferenced object behind: it is
 * logged, not reported to the user as a failed request.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class AvatarCleanup {

  private final ObjectStorage storage;

  void deleteAfterCommit(String key) {
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
      @Override
      public void afterCommit() {
        try {
          storage.delete(key);
        } catch (StorageUnavailableException ex) {
          log.warn("Could not delete unreferenced photo {}", key, ex);
        }
      }
    });
  }
}
