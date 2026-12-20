-- Direct messages between two members (ADR-0015).

-- One conversation per pair of members, stored in id order so (a, b) and (b, a) are one row.
create table conversations (
  id              uuid primary key,
  user_low        uuid not null references users (id) on delete cascade,
  user_high       uuid not null references users (id) on delete cascade,
  -- The latest message (UUIDv7, so time-ordered): sorts the inbox and tells what is unread.
  last_message_id uuid,
  created_at      timestamptz not null,
  updated_at      timestamptz not null,
  version         bigint not null default 0,
  constraint uq_conversations_pair unique (user_low, user_high),
  constraint ck_conversations_order check (user_low < user_high)
);

-- Each member's side of a conversation: the inbox index, and how far they have read.
create table conversation_members (
  conversation_id      uuid not null references conversations (id) on delete cascade,
  user_id              uuid not null references users (id) on delete cascade,
  last_read_message_id uuid,
  primary key (conversation_id, user_id)
);
create index ix_conversation_members_user on conversation_members (user_id);

create table messages (
  id              uuid primary key,
  conversation_id uuid not null references conversations (id) on delete cascade,
  sender_id       uuid not null references users (id) on delete cascade,
  body            varchar(2000) not null,
  created_at      timestamptz not null,
  updated_at      timestamptz not null,
  version         bigint not null default 0
);
-- A conversation's history, newest first.
create index ix_messages_conversation on messages (conversation_id, id desc);
