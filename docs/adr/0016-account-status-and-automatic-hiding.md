# ADR-0016: Account status and automatic hiding

- Status: accepted
- Date: 2026-12-21

## Context

[ADR-0011](0011-blocking-and-reports.md) left two gaps: reported content stayed visible until a moderator looked at it, and nothing could be done about an abusive profile. Members also had only one way out, an immediate and permanent deletion through the API, with no confirmation and no way to just take a break.

## Decision

**Status is timestamps on `users`, not a state column.** `deactivated_at` and `deletion_due_at` belong to the member; `suspended_at` and `suspended_until` belong to the moderators. They are independent: someone suspended while deactivated is still deactivated when the suspension ends. A suspension with an end lapses by itself, because "suspended" is computed against the clock; no job has to run.

**An inactive account does not exist for other modules.** `UserDirectory` leaves it out of every lookup, and anything under `/users/{userId}/**` answers 404. Modules therefore keep working with the rule they already had (an unknown user), instead of each one learning about statuses. Nothing is deleted, so coming back restores everything.

**Members close their account by confirming the password:**

- `POST /users/me/deactivation` hides the account. Signing in again reactivates it.
- `POST /users/me/deletion` hides it the same way and sets `deletion_due_at` 14 days ahead (`wint.account.deletion-grace-period`). Signing in before then calls the deletion off. Once the date passes, an hourly job deletes the account, and the foreign keys delete what it owns. It replaces `DELETE /users/me`: a `DELETE` body has no defined meaning in HTTP and some proxies drop it.

Both end every session and share a strict rate limit, since they check a password.

**A suspension is always a moderator's decision.** The `SUSPEND` verdict takes a number of days (1 to 365), or none to last until a moderator lifts it. It also removes the reported post or comment. Moderators cannot be suspended this way. The person learns about it, and when it ends, only after giving the right password, so sign-in does not tell strangers who is suspended.

**Reports alone can only hide, and only posts and comments.** When `wint.moderation.auto-hide-after` (10) different people have open reports on an item, it is hidden from everyone but its author, who sees that it is under review. Only active accounts with a verified email count. The item waits in the queue as before: *dismiss* shows it again, *remove* deletes it. Profiles are never hidden automatically: a small group could silence anyone, and a whole account is too much to take away without a person deciding.

**Checks happen on writes.** Access tokens live 15 minutes and are not revocable, so every non-read request by a signed-in user checks the account (one primary-key read). Refresh checks it too.

## Consequences

- Someone suspended can keep *reading* for up to 15 minutes, and an open live stream or message socket lasts until its token expires.
- Hidden posts and inactive authors are filtered after the page is read, so a page can come out shorter than its limit. The cursor stays correct. Counters still include them.
- During the 14 days the email address and username stay taken, and nothing is erased. Signing in is the only way to cancel, so someone who signs in just to look cancels too.
- A deletion already asked for goes ahead even if the account is suspended meanwhile.
- With the threshold at 10, small communities will rarely hide anything automatically; until then, reported content waits for a moderator while visible.
- Deleting an account also deletes its conversations for the other person.
- A suspended member cannot delete the account by themselves, because they cannot sign in; an operator has to do it.
- There is no appeal flow and no email about a suspension yet.
