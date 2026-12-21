package com.wint.user.application;

import com.wint.shared.validation.WebUrls;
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
    @URL(regexp = WebUrls.HTTP) @Size(max = 255) String github,
    @URL(regexp = WebUrls.HTTP) @Size(max = 255) String linkedin,
    @URL(regexp = WebUrls.HTTP) @Size(max = 255) String instagram,
    @URL(regexp = WebUrls.HTTP) @Size(max = 255) String facebook,
    @URL(regexp = WebUrls.HTTP) @Size(max = 255) String twitter
  ) {

    SocialLinksView toView() {
      return new SocialLinksView(github, linkedin, instagram, facebook, twitter);
    }
  }
}
