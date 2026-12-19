-- Spring Modulith's event publication registry (transactional outbox): an event published in a
-- transaction is stored with it, and removed once its listener completes. Schema from
-- spring-modulith-events-jdbc 2.2 (schemas/v2/schema-postgresql.sql).
create table event_publication (
  id                     uuid primary key,
  listener_id            text not null,
  event_type             text not null,
  serialized_event       text not null,
  publication_date       timestamptz not null,
  completion_date        timestamptz,
  status                 text,
  completion_attempts    int,
  last_resubmission_date timestamptz
);
create index event_publication_serialized_event_hash_idx on event_publication using hash (serialized_event);
create index event_publication_by_completion_date_idx on event_publication (completion_date);

create table notifications (
  id           uuid primary key,
  recipient_id uuid not null references users (id) on delete cascade,
  actor_id     uuid not null references users (id) on delete cascade,
  type         varchar(20) not null check (type in ('POST_LIKED', 'POST_COMMENTED', 'USER_FOLLOWED')),
  post_id      uuid references posts (id) on delete cascade,
  comment_id   uuid references comments (id) on delete cascade,
  excerpt      varchar(100),
  created_at   timestamptz not null,
  read_at      timestamptz,
  -- Liking, unliking and liking again notifies once. Comments differ by comment_id.
  constraint notifications_once unique nulls not distinct (recipient_id, actor_id, type, post_id, comment_id)
);

-- The inbox, newest first, and the unread badge.
create index notifications_inbox on notifications (recipient_id, id desc);
create index notifications_unread on notifications (recipient_id) where read_at is null;
