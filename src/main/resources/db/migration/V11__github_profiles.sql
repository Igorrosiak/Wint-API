-- A cached copy of each member's public GitHub data (ADR-0013). One row per Wint user; the login
-- says which GitHub account it describes, so changing the profile link invalidates it.
create table github_profiles (
  user_id    uuid primary key references users (id) on delete cascade,
  login      varchar(39) not null,
  -- FOUND: payload holds the overview (JSON). MISSING: GitHub has no such account.
  status     varchar(10) not null check (status in ('FOUND', 'MISSING')),
  payload    text,
  fetched_at timestamptz not null
);
