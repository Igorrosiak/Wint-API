package com.wint.moderation.application;

/** Whether the current user blocked someone. Says nothing about the other direction. */
public record BlockStatus(boolean blocked) {
}
