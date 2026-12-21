# ADR-0013: GitHub activity on profiles, cached in PostgreSQL

- Status: accepted
- Date: 2026-12-20

## Context

For developers, what they build says more than what they write about it. Most Wint members link a GitHub account on their profile. Showing their most relevant repositories and languages makes the profile a better calling card. That data lives in GitHub's REST API, which allows 60 unauthenticated requests an hour per server address (5,000 with a token), and which can be slow or down.

## Decision

- **A `github` module**, depending only on `user`, reads the login from the member's profile link (`https://github.com/ada`, `github.com/ada/` or `ada`; GitHub's login rules, so nothing else reaches the URL path) and serves `GET /api/v1/users/{userId}/github`.
- **Read-through cache in PostgreSQL** (`github_profiles`, one row per member): served while younger than `wint.github.ttl` (6 h). It survives restarts and is shared by every API instance, unlike an in-memory cache. Accounts GitHub does not know are cached too (`MISSING`), so a wrong link does not spend the request budget on every profile view. The row records the login it describes: changing the link refetches.
- **Stale over failure.** When GitHub is down, slow (5 s timeouts) or rate limited, the last copy is served, however old, with its `fetchedAt`. Only with no copy at all does the API answer 503 `github.unavailable`. No database transaction stays open during the call to GitHub.
- **Only the shape the profile needs is stored**: the 6 most starred own repositories (forks and archived ones left out; ties broken by the latest push) and the 5 most used languages by number of repositories. `GitHubApi` is a port in `application`; the HTTP client is in `infrastructure` (rule R3), and the tests run against a local fake GitHub.
- **Optional token** (`GITHUB_TOKEN`) raises the limit. It is never required: Wint works without it.
- **No real people in demo data.** The fictional demo profiles link no GitHub account; the demo account links `octocat`, GitHub's own example account.

## Consequences

- After a failure, GitHub is left alone for a minute (`wint.github.pause`): insisting only delays pages and prolongs the limit. The pause is per instance.
- A profile shows GitHub data up to 6 hours old. Members cannot force a refresh yet; that would need its own rate limit.
- The first view after the cache expires waits for GitHub (bounded by the timeouts). Refreshing in the background, or for active members ahead of time, is the next step if that shows up in latency metrics (`wint.github.lookups{result=hit|miss|stale}`).
- Members with more than 100 repositories are ranked among their 100 most recently pushed.
