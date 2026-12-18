package com.wint.shared.storage;

/** The object storage could not be reached or refused the operation. Callers may retry later. */
public class StorageUnavailableException extends RuntimeException {

  StorageUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}
