-- Email verification. Accounts that predate it keep working as they did: they count as verified.
alter table users add column email_verified_at timestamptz;
update users set email_verified_at = created_at;

-- Single-use links sent by email (password reset, email verification). Only the SHA-256 of the
-- token is stored; the raw value exists in the email alone.
create table account_tokens (
  id uuid primary key,
  user_id uuid not null references users (id) on delete cascade,
  purpose varchar(30) not null,
  token_hash varchar(64) not null unique,
  created_at timestamptz not null,
  expires_at timestamptz not null,
  used_at timestamptz
);
create index ix_account_tokens_user on account_tokens (user_id, purpose);
create index ix_account_tokens_expires on account_tokens (expires_at);
