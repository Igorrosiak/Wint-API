-- Blocks: either side of a pair stops seeing and reaching the other.
create table blocks (
  id uuid primary key,
  blocker_id uuid not null references users (id) on delete cascade,
  blocked_id uuid not null references users (id) on delete cascade,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  version bigint not null default 0,
  constraint uq_blocks_pair unique (blocker_id, blocked_id),
  constraint ck_blocks_not_self check (blocker_id <> blocked_id)
);
create index ix_blocks_blocker on blocks (blocker_id, id desc);
create index ix_blocks_blocked on blocks (blocked_id);

-- Reports of posts, comments and users, reviewed by moderators. The reported text is copied
-- (snapshot), so the review sees what was reported even if it is edited or deleted afterwards.
create table reports (
  id uuid primary key,
  reporter_id uuid not null references users (id) on delete cascade,
  target_type varchar(20) not null,
  target_id uuid not null,
  target_owner_id uuid references users (id) on delete set null,
  snapshot varchar(3000) not null,
  reason varchar(30) not null,
  details varchar(1000),
  status varchar(20) not null,
  created_at timestamptz not null,
  resolved_at timestamptz,
  resolved_by uuid references users (id) on delete set null,
  constraint uq_reports_once unique (reporter_id, target_type, target_id)
);
-- The moderation queue: open reports, newest first.
create index ix_reports_open on reports (id desc) where status = 'OPEN';
create index ix_reports_target on reports (target_type, target_id);
