# ADR-0012: Mentions and hashtags read from the text

- Status: accepted
- Date: 2026-12-20

## Context

People want to call someone into a conversation (`@ana`) and to group posts by topic (`#postgresql`), so others can find them. Both live inside free text that its author can edit later.

## Decision

- **The text is the source of truth.** `PostText` (in `post.domain`) reads mentions and hashtags out of a post or comment every time it is written. Nothing else stores who was mentioned. The front end highlights the same tokens with the same rules (`src/shared/lib/tokens.ts`), and each side's tests pin them.
- **Rules.** A mention is `@` plus a username (3 to 30 of `A–Z a–z 0–9 _ . -`) not glued to a word, so `me@wint.dev` mentions nobody, and a trailing `.` or `-` ends the sentence, not the name. A hashtag is `#`, a letter, then letters, digits or `_` (Unicode, so `#programação` works), not inside a word, a URL fragment (`/#about`) or an HTML entity (`&#39;`). Tags are stored in Unicode NFC and lowercase, so `#Java` and `#java` are one tag. At most 10 mentions and 10 tags count per text; the rest stay plain text.
- **Mentions are an event, notifications are idempotent.** `post` resolves the usernames through `UserDirectory`, drops unknown names and the author, and publishes `PeopleMentioned`. `notification` stores a `MENTIONED` notification per person. The existing `notifications_once` key (recipient, actor, type, post, comment) makes it once per post or comment, so an edit that keeps a mention can announce it again without notifying twice. Blocks apply, as for every notification.
- **Hashtags are an index next to the post.** `post_hashtags(post_id, tag, created_at)` is an `@ElementCollection` of `Post`, rewritten from the content on publish and edit. Unchanged tags keep their row and timestamp. A tag's posts are a keyset page on `(tag, post_id desc)`, with the reader's blocks applied like the other lists.
- **Trending counts people, not posts.** The tags used in the last 7 days rank by distinct authors, then posts. One account repeating a tag fifty times does not make it trend.

## Consequences

- Renaming a username does not rewrite old texts: an old `@oldname` links to a profile that no longer exists. Usernames cannot be changed today, so this is accepted.
- Trending is an aggregate over a week of `post_hashtags` (index on `created_at`). That is cheap at this scale. If it grows, precompute it every few minutes into a small table, or cache the response; the endpoint already tells clients it changes slowly.
- Posts are not re-tagged when the rules change: a backfill migration would be needed, like the one in V10.
