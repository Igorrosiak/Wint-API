-- Mentions notify the person mentioned; hashtags group posts by topic. See ADR-0012.

alter table notifications drop constraint notifications_type_check;
alter table notifications add constraint notifications_type_check
  check (type in ('POST_LIKED', 'POST_COMMENTED', 'USER_FOLLOWED', 'MENTIONED'));

-- A post's tags, read from its content on every write (lowercase, Unicode NFC, at most 10).
create table post_hashtags (
  post_id    uuid not null references posts (id) on delete cascade,
  tag        varchar(50) not null,
  created_at timestamptz not null default now(),
  primary key (post_id, tag)
);
-- A tag's posts, newest first (post ids are time-ordered UUIDv7).
create index ix_post_hashtags_tag on post_hashtags (tag, post_id desc);
-- Trending: the tags used in the last days.
create index ix_post_hashtags_recent on post_hashtags (created_at) include (tag, post_id);

-- Tags of the posts that already exist, with the rules of com.wint.post.domain.PostText.
insert into post_hashtags (post_id, tag, created_at)
select distinct p.id, lower(match[1]), p.created_at
from posts p, regexp_matches(normalize(p.content, NFC), '(?<![[:alnum:]_#&/])#([[:alpha:]][[:alnum:]_]{0,49})', 'g') as match
on conflict do nothing;
