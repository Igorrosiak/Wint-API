---
name: review-change
description: Review a Wint API change for the kinds of bug this project has really had and the build cannot catch, such as races, data leaks and slow transactions. Use before opening a pull request or when asked to review a branch.
---

# Review a change

Read `git diff origin/main...HEAD` and the code around it. The build already checks style, layers, module boundaries and coverage, so spend no time there. Most questions below come from bugs found in this repository.

**Two requests at once**
- Is there a check followed by an insert (`exists...` then `save`)? Use `insert ... on conflict`, as `FollowRepository.insertOnce` does, or a lock.
- Is a count read after a write in the same transaction? Concurrent transactions do not see each other; notification counts came out wrong this way.
- Can the row being referenced be deleted in between? `NotificationTargetRaceTest` shows how to reproduce that with two connections.
- Can someone act on an outdated screen, such as deciding a report twice?

**Leaks**
- Can the client choose a sort or filter column? Sorting by `passwordHash` once revealed its order.
- Are `%` and `_` from users treated literally in `LIKE`? Is every page size capped?
- Is a new `GET` public because of its path in `SecurityConfig`?
- Do blocked people, inactive accounts and hidden content stay out of every new list and count?

**Slow or failing dependencies**
- Does a transaction stay open during storage, email, HTTP or image work?
- When the other service is down, does each request try again, or is there a pause and a fallback?
- Is there a query per item of a list?

**Contract**
- Are new nullable fields `@Nullable`? Do limits match the column lengths? Did a field change in a way that breaks the current front end?

**Report** only problems you can explain with a concrete sequence of events, the most serious first, with file and line. For a race or a leak, write the failing test before the fix. Say what you did not check.
