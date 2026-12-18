package com.wint.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record SocialLinks(
  @Column(name = "github_link") String github,
  @Column(name = "linkedin_link") String linkedin,
  @Column(name = "instagram_link") String instagram,
  @Column(name = "facebook_link") String facebook,
  @Column(name = "twitter_link") String twitter
) {

  public static SocialLinks empty() {
    return new SocialLinks(null, null, null, null, null);
  }
}
