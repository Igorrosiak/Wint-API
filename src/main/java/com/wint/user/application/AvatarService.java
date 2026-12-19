package com.wint.user.application;

import com.wint.shared.storage.ObjectStorage;
import com.wint.user.UserAccount;
import com.wint.user.domain.User;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class AvatarService {

  static final String PREFIX = "avatars/";

  private final UserService userService;
  private final AvatarImages images;
  private final ObjectStorage storage;
  private final AvatarCleanup cleanup;

  /**
   * Stores the normalized photo under a new key before the row points at it, and deletes the
   * previous object only after the transaction commits, so a failure never leaves the profile
   * pointing at a missing photo.
   */
  public UserAccount change(UUID userId, byte[] upload) {
    AvatarImages.Avatar avatar = images.normalize(upload);
    String key = PREFIX + "%s/%s.%s".formatted(userId, UUID.randomUUID(), avatar.extension());
    storage.put(key, avatar.content(), avatar.contentType());
    User user = userService.load(userId);
    user.changeAvatar(key).ifPresent(cleanup::deleteAfterCommit);
    return UserViews.account(user);
  }

  public UserAccount remove(UUID userId) {
    User user = userService.load(userId);
    user.changeAvatar(null).ifPresent(cleanup::deleteAfterCommit);
    return UserViews.account(user);
  }
}
