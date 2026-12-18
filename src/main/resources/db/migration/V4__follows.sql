-- The follow graph.
create table follows (
  id uuid primary key,
  follower_id uuid not null references users (id) on delete cascade,
  followee_id uuid not null references users (id) on delete cascade,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  version bigint not null default 0,
  constraint uq_follows_pair unique (follower_id, followee_id),
  constraint ck_follows_not_self check (follower_id <> followee_id)
);
-- Keyset pagination of both lists (newest follow first).
create index ix_follows_followee on follows (followee_id, id desc);
create index ix_follows_follower on follows (follower_id, id desc);
