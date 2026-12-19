package com.wint.shared.storage;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

final class S3ObjectStorage implements ObjectStorage {

  private final S3Client s3;
  private final String bucket;

  S3ObjectStorage(S3Client s3, String bucket) {
    this.s3 = s3;
    this.bucket = bucket;
  }

  @Override
  public void put(String key, byte[] content, String contentType) {
    RequestBody body = RequestBody.fromBytes(content);
    call("store", key, () -> s3.putObject(request -> request.bucket(bucket).key(key).contentType(contentType), body));
  }

  @Override
  public Optional<StoredObject> get(String key) {
    return call("read", key, () -> {
      try {
        ResponseBytes<GetObjectResponse> object = s3.getObjectAsBytes(request -> request.bucket(bucket).key(key));
        return Optional.of(new StoredObject(object.asByteArray(), object.response().contentType()));
      } catch (NoSuchKeyException ex) {
        return Optional.<StoredObject>empty();
      }
    });
  }

  @Override
  public void delete(String key) {
    call("delete", key, () -> s3.deleteObject(request -> request.bucket(bucket).key(key)));
  }

  @Override
  public void forEach(String prefix, Consumer<ObjectSummary> action) {
    call("list", prefix, () -> {
      s3.listObjectsV2Paginator(request -> request.bucket(bucket).prefix(prefix)).contents()
        .forEach(object -> action.accept(new ObjectSummary(object.key(), object.lastModified())));
      return null;
    });
  }

  /** Keeps the AWS SDK's exceptions inside this class: callers only see the storage abstraction. */
  private <T> T call(String action, String key, Supplier<T> operation) {
    try {
      return operation.get();
    } catch (SdkException ex) {
      throw new StorageUnavailableException("Could not " + action + " object " + key, ex);
    }
  }
}
