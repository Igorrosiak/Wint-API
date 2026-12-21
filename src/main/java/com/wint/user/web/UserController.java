package com.wint.user.web;

import com.wint.shared.security.CurrentUserId;
import com.wint.user.UserAccount;
import com.wint.user.UserDirectory;
import com.wint.user.application.AccountStatusService;
import com.wint.user.application.AvatarService;
import com.wint.user.application.ChangePasswordRequest;
import com.wint.user.application.PasswordConfirmation;
import com.wint.user.application.RegisterUserRequest;
import com.wint.user.application.ScheduledDeletion;
import com.wint.user.application.UpdateProfileRequest;
import com.wint.user.application.UserProfile;
import com.wint.user.application.UserService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
class UserController {

  private final UserService userService;
  private final UserDirectory userDirectory;
  private final AvatarService avatarService;
  private final AccountStatusService accountStatus;

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  UserAccount register(@RequestBody @Valid RegisterUserRequest request) {
    return userService.register(request);
  }

  /**
   * Sorted by name, always. Binding Spring's Pageable here would let anyone order people by a
   * private column ({@code sort=email}) and read it from the order.
   */
  @GetMapping
  Page<UserProfile> search(
    @RequestParam(name = "q", defaultValue = "") String query,
    @RequestParam(defaultValue = "0") int page,
    @RequestParam(defaultValue = "20") int size
  ) {
    return userService.search(query, page, size);
  }

  @GetMapping("/{username}")
  UserProfile getProfile(@PathVariable String username) {
    return userService.getProfile(username);
  }

  @GetMapping("/me")
  UserAccount me(@CurrentUserId UUID userId) {
    return userDirectory.getAccount(userId);
  }

  @PutMapping("/me")
  UserAccount updateProfile(@CurrentUserId UUID userId, @RequestBody @Valid UpdateProfileRequest request) {
    return userService.updateProfile(userId, request);
  }

  @PutMapping("/me/password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void changePassword(@CurrentUserId UUID userId, @RequestBody @Valid ChangePasswordRequest request) {
    userService.changePassword(userId, request);
  }

  /** JPEG or PNG; cropped to a square, resized and re-encoded server-side. */
  @PutMapping(path = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  UserAccount changeAvatar(@CurrentUserId UUID userId, @RequestPart("file") MultipartFile file) throws IOException {
    return avatarService.change(userId, file.getBytes());
  }

  @DeleteMapping("/me/avatar")
  UserAccount removeAvatar(@CurrentUserId UUID userId) {
    return avatarService.remove(userId);
  }

  /** Hides the account; signing in again brings it back. Ends every session. */
  @PostMapping("/me/deactivation")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void deactivate(@CurrentUserId UUID userId, @RequestBody @Valid PasswordConfirmation confirmation) {
    accountStatus.deactivate(userId, confirmation);
  }

  /**
   * Hides the account now and deletes it after a grace period; signing in before cancels that.
   * A POST because it carries the password, which a DELETE body may lose on the way.
   */
  @PostMapping("/me/deletion")
  @ResponseStatus(HttpStatus.ACCEPTED)
  ScheduledDeletion scheduleDeletion(@CurrentUserId UUID userId,
    @RequestBody @Valid PasswordConfirmation confirmation) {
    return accountStatus.scheduleDeletion(userId, confirmation);
  }
}
