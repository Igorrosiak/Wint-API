-- Deleting an account is deactivating it with a date: until then, signing in brings it back (ADR-0016).
alter table users
  add column deletion_due_at timestamptz,
  add constraint ck_users_deletion check (deletion_due_at is null or deactivated_at is not null);
create index ix_users_deletion_due on users (deletion_due_at) where deletion_due_at is not null;
