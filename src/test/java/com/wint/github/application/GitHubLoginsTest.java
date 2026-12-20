package com.wint.github.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GitHubLoginsTest {

  @Test
  void readsTheLoginOutOfProfileLinks() {
    assertThat(GitHubLogins.of("https://github.com/ada-l")).contains("ada-l");
    assertThat(GitHubLogins.of("http://www.github.com/Ada/")).contains("Ada");
    assertThat(GitHubLogins.of("github.com/ada?tab=repositories")).contains("ada");
    assertThat(GitHubLogins.of(" ada ")).contains("ada");
  }

  @Test
  void refusesWhatIsNotAnAccount() {
    assertThat(GitHubLogins.of("https://github.com/ada/wint")).isEmpty();
    assertThat(GitHubLogins.of("https://gitlab.com/ada")).isEmpty();
    assertThat(GitHubLogins.of("https://github.com/-ada")).isEmpty();
    assertThat(GitHubLogins.of("https://github.com/a--b")).isEmpty();
    assertThat(GitHubLogins.of("../../admin")).isEmpty();
  }
}
