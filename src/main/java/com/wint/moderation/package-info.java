/**
 * Blocking users and reporting content for review. Other modules ask {@link com.wint.moderation.BlockList}
 * whom to hide, file reports through {@link com.wint.moderation.ContentReports}, and react to
 * {@link com.wint.moderation.UserBlocked}, {@link com.wint.moderation.ContentHidden} and
 * {@link com.wint.moderation.ContentRemoved}.
 * Depends only on the user module.
 */
package com.wint.moderation;
