-- People search matches any part of a name or username (LIKE '%term%'), which a b-tree cannot
-- serve: without these, every keystroke in the search box scans the whole table.
create extension if not exists pg_trgm;

-- An extension lives in one schema of the database, not always the one being migrated, so its
-- operator class is named with the schema it is found in.
do $$
declare
  ext_schema text;
begin
  select n.nspname into ext_schema
  from pg_extension e join pg_namespace n on n.oid = e.extnamespace
  where e.extname = 'pg_trgm';

  execute format('create index ix_users_name_trgm on users using gin (lower(name) %I.gin_trgm_ops)', ext_schema);
  execute format('create index ix_users_username_trgm on users using gin (lower(username) %I.gin_trgm_ops)', ext_schema);
end $$;
