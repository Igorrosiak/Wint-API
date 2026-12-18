package com.wint.user.application;

import com.wint.user.SocialLinksView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record UpdateProfileRequest(
  @NotBlank @Size(max = 120) String name,
  @Size(max = 1000) String presentation,
  @Valid SocialLinksRequest links
) {

  public record SocialLinksRequest(
    @URL String github,
    @URL String linkedin,
    @URL String instagram,
    @URL String facebook,
    @URL String twitter
  ) {

    SocialLinksView toView() {
      return new SocialLinksView(github, linkedin, instagram, facebook, twitter);
    }
  }
}
