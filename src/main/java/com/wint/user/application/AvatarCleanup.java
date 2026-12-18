package com.wint.user.application;

import com.wint.shared.storage.ObjectStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Deletes a photo object once the database no longer references it (after commit). */
@Component
@RequiredArgsConstructor
class AvatarCleanup {

  private final ObjectStorage storage;

  void deleteAfterCommit(String key) {
    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
      @Override
      public void afterCommit() {
        storage.delete(key);
      }
    });
  }
}
