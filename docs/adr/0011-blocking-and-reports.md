# ADR-0011: Blocking and reporting, in a moderation module

- Status: accepted; the consequences about suspension and automatic hiding are superseded by [ADR-0016](0016-account-status-and-automatic-hiding.md)
- Date: 2026-12-19

## Context

Wint is about to host more user-generated content (mentions, hashtags, direct messages). Before that, people need a way to stop someone from reaching them, and the operators need a way to hear about and remove abusive content.

## Decision

- **A `moderation` module owns blocks and reports** and depends only on `user`. Its public API is `BlockList` (who is hidden from whom), `ContentReports` (file a report about content another module owns), and two events, `UserBlocked` and `ContentRemoved`. `post`, `network` and `notification` depend on it; it depends on none of them, so there is no cycle.
- **Blocks are mutual and silent.** Neither side sees the other's posts or comments, nor can follow, like or comment across the block, and no notification crosses it. The blocked person is not told: their requests fail with the same generic "cannot interact" error, and only the blocker can list their blocks.
- **Hidden authors are filtered in the queries** (`author_id not in (...)`). A user's block list is small, so passing it is cheap, and filtering in SQL keeps cursor pages full. The follow removal is asynchronous (`UserBlocked` → `network`). Until it runs, the feed still hides the posts, because it applies the same filter.
- **Reports keep a snapshot** of the reported text, so the review sees what was reported even if it is edited or deleted afterwards. A user reports a given item once (`uq_reports_once`); repeats are accepted and ignored. Nobody can report their own content.
- **One decision per target.** Moderators see the open queue, with how many people reported the same item, and decide once: *dismiss* or *remove*. The decision resolves every open report about that item. *Remove* publishes `ContentRemoved`; `post` deletes the post or comment.
- **Moderators are users with the `ADMIN` role**, granted in the database and never through the API. The role travels in the access token's `roles` claim, mapped to `ROLE_ADMIN`; `/api/v1/admin/**` requires it. A role change applies at the next token refresh (at most 15 minutes).
- Reporting is rate limited (20 an hour per user).

## Consequences

- Profiles can be reported, but the only verdict for them today is *dismiss*. Suspending accounts is the natural next step.
- No automatic action: content stays visible until a moderator decides. Auto-hiding content after N independent reports is easy to add on top of `openReportsOnTarget`.
- Each request that lists posts makes one extra indexed query for the reader's blocks. If that ever shows up in profiles, cache it per user with a short TTL.
