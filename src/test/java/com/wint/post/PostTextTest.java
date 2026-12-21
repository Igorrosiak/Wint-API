package com.wint.post;

import static org.assertj.core.api.Assertions.assertThat;

import com.wint.post.domain.PostText;
import org.junit.jupiter.api.Test;

class PostTextTest {

  @Test
  void mentionsAreUsernamesNotGluedToAWord() {
    assertThat(PostText.mentions("Thanks @Ada_L. and @grace-h, cc @ada_l! Mail me at me@wint.dev"))
      .containsExactly("ada_l", "grace-h");
  }

  @Test
  void tooShortOrRepeatedMentionsAreIgnored() {
    assertThat(PostText.mentions("@ab @@abc @abc @abc")).containsExactly("abc");
  }

  @Test
  void mentionsStopAtTen() {
    String many = "@user01 @user02 @user03 @user04 @user05 @user06 @user07 @user08 @user09 @user10 @user11";
    assertThat(PostText.mentions(many)).hasSize(PostText.MAX_MENTIONS).doesNotContain("user11");
  }

  @Test
  void hashtagsAreLowercasedUnicodeWords() {
    assertThat(PostText.hashtags("#Java, #programação e #Java de novo; #2026 não é tag, #k8s é"))
      .containsExactly("java", "programação", "k8s");
  }

  @Test
  void urlFragmentsAndEntitiesAreNotHashtags() {
    assertThat(PostText.hashtags("see https://wint.dev/#about, a&#39;b and issue#12")).isEmpty();
  }

  @Test
  void decomposedAccentsMakeTheSameTag() {
    String decomposed = "#programac\u0327a\u0303o";
    assertThat(PostText.hashtags(decomposed)).containsExactly("programação");
  }

  @Test
  void tagsTypedByReadersAreNormalized() {
    assertThat(PostText.normalizeHashtag("#Java")).contains("java");
    assertThat(PostText.normalizeHashtag("PostgreSQL")).contains("postgresql");
    assertThat(PostText.normalizeHashtag("12")).isEmpty();
    assertThat(PostText.normalizeHashtag("two words")).isEmpty();
  }
}
