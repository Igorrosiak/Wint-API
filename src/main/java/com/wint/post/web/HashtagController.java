package com.wint.post.web;

import com.wint.post.application.HashtagService;
import com.wint.post.application.PostView;
import com.wint.post.application.TrendingTag;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.security.CurrentUserId;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hashtags")
@RequiredArgsConstructor
class HashtagController {

  private final HashtagService hashtags;

  @GetMapping("/trending")
  List<TrendingTag> trending() {
    return hashtags.trending();
  }

  @GetMapping("/{tag}/posts")
  CursorPage<PostView> tagged(@PathVariable String tag,
    @CurrentUserId(required = false) @Nullable UUID readerId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return hashtags.tagged(tag, readerId, CursorRequest.of(cursor, limit));
  }
}
