-- Accounts out of sight without being deleted: deactivated by their owner (signing in brings them
-- back), or suspended by a moderator, for a while or, with no end, until reinstated (ADR-0016).
alter table users
  add column deactivated_at timestamptz,
  add column suspended_at timestamptz,
  add column suspended_until timestamptz,
  add constraint ck_users_suspension check (suspended_until is null or suspended_at is not null);
-- The moderators' list of suspended accounts.
create index ix_users_suspended on users (id desc) where suspended_at is not null;

-- Content hidden while its reports wait for a moderator; its author still sees it.
alter table posts add column hidden_at timestamptz;
alter table comments add column hidden_at timestamptz;
