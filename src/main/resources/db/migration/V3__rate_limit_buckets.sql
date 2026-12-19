-- Token-bucket state for rate limiting (Bucket4j), shared by every API instance.
create table rate_limit_buckets (
  id varchar(200) primary key,
  state bytea,
  expires_at bigint
);
create index ix_rate_limit_buckets_expires on rate_limit_buckets (expires_at);
