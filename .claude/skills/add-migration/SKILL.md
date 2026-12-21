---
name: add-migration
description: Write a Flyway migration for Wint API that is safe on existing data and matches the JPA entities. Use for any new table, column, index, constraint or data fix.
---

# Add a migration

1. **Next number.** Look at `src/main/resources/db/migration` and at open branches: two branches with the same version break the second one to merge. Name it `V<n>__<what_it_does>.sql`. Never edit a version that is on `main`.
2. **Tables** follow `V4__follows.sql`:
   - `id uuid primary key`, `created_at`, `updated_at` and `version`, which `BaseEntity` maps;
   - a foreign key to `users` with `on delete cascade`, unless the row must outlive the account;
   - names by kind: `uq_` unique, `ck_` check, `ix_` index;
   - rules that must always hold are constraints, not only Java checks.
3. **Indexes** follow the query. Cursor lists need `(owner_column, id desc)`. Index foreign keys used to filter or cascade.
4. **Existing rows.** For a required column on a table with data: add it nullable, fill it, then set `not null`, in the same file. Flyway runs each file in one transaction, so long updates hold their locks until the end; say so if the table can be large.
5. **Running instances.** During a deploy the old version still runs against the new schema. Do not drop or rename a column the released code uses: stop using it first, drop it in a later release.
6. **Entity.** Hibernate only validates (`ddl-auto=validate`), so a mismatch fails at startup. Keep `length` and `nullable` equal to the SQL.
7. **Demo data.** If the local seed should show the feature, or a new required column breaks it, update `src/main/resources/db/seed/`.

Check with `./mvnw test -Dtest=LocalDemoDataTest`, which applies every migration and the demo seed to an empty schema. No test covers existing rows after V2: for a data fix, write one like `LegacyDataMigrationTest`. Then run `./mvnw verify` and update `docs/domain-model.md`.
