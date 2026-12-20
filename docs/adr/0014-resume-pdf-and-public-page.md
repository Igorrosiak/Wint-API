# ADR-0014: PDF résumés and a server-rendered public profile page

- Status: accepted
- Date: 2026-12-20

## Context

Members want to hand their profile to someone outside Wint: attach a résumé to an application, or paste a link in a chat or post. The app is a single-page application. Link previews (in chat apps and social networks) are built by crawlers that run no JavaScript, so a link to the SPA previews as a blank "Wint" page. Moving the front end to a server-rendering framework (Next.js) for one page would change its whole build, hosting and data flow.

## Decision

- **A `resume` module** builds a `Resume` from public data only (`PublicProfile`, experience, skills, portfolio), through small public APIs the section modules now expose (`WorkHistory`, `SkillList`, `Portfolio`). It never sees the email or the birth date.
- **The PDF** (`GET /api/v1/users/{username}/resume.pdf`) is drawn with Apache PDFBox (Apache License 2.0) and the PDF standard fonts. Nothing is embedded, so a résumé weighs a few kilobytes. These fonts draw Latin-1, which covers Portuguese; characters they cannot draw (emoji, other scripts) become `?` instead of failing the document. It is public like the profile, rate limited (30 per 10 minutes per address) and cacheable for 5 minutes.
- **The public page** (`GET /u/{username}`) is plain HTML rendered by the API, with Open Graph and Twitter tags (`og:title`, `og:description`, `og:image` = the photo, `og:url`), a canonical URL, and the résumé in readable form, with links to the full profile and the PDF. Every piece of user text is HTML-escaped. The page has no scripts and a strict CSP (`default-src 'none'`). The web app's nginx (and Vite in development) routes `/u/` to the API, so the link stays on the app's domain.
- **No Next.js.** The one page that needs server rendering is rendered by the server that already has the data.
- Absolute links use `wint.resume.app-url` (`APP_URL`), the public address of the web app.

## Consequences

- The page and the PDF share their wording (`ResumeText`) but not their layout: changing what a résumé shows means changing both renderers.
- The PDF uses Helvetica only. Supporting every script would mean embedding a Unicode font (hundreds of KB per file, plus a font license to track).
- Résumés are rendered on each request (milliseconds), behind the rate limit and a 5-minute cache. If they become popular, cache the bytes per member and invalidate on profile changes.
