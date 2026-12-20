package com.wint.post.application;

/** A tag in use lately: how many people used it, and in how many posts. */
public record TrendingTag(String tag, long people, long posts) {
}
