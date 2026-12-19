-- Posts, likes and comments.
create table posts (
  id uuid primary key,
  author_id uuid not null references users (id) on delete cascade,
  content varchar(3000) not null,
  edited_at timestamptz,
  like_count integer not null default 0 check (like_count >= 0),
  comment_count integer not null default 0 check (comment_count >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  version bigint not null default 0
);
-- A profile's posts, and the feed's "posts by the people I follow", newest first.
create index ix_posts_author on posts (author_id, id desc);

create table post_likes (
  post_id uuid not null references posts (id) on delete cascade,
  user_id uuid not null references users (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (post_id, user_id)
);
create index ix_post_likes_user on post_likes (user_id);

create table comments (
  id uuid primary key,
  post_id uuid not null references posts (id) on delete cascade,
  author_id uuid not null references users (id) on delete cascade,
  content varchar(1000) not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  version bigint not null default 0
);
create index ix_comments_post on comments (post_id, id desc);
create index ix_comments_author on comments (author_id);

-- Denormalized counters, kept by triggers so they stay right for every write path, including
-- rows removed by ON DELETE CASCADE when a user deletes their account.
create function posts_track_likes() returns trigger language plpgsql as $$
begin
  if tg_op = 'INSERT' then
    update posts set like_count = like_count + 1 where id = new.post_id;
  else
    update posts set like_count = like_count - 1 where id = old.post_id;
  end if;
  return null;
end;
$$;

create function posts_track_comments() returns trigger language plpgsql as $$
begin
  if tg_op = 'INSERT' then
    update posts set comment_count = comment_count + 1 where id = new.post_id;
  else
    update posts set comment_count = comment_count - 1 where id = old.post_id;
  end if;
  return null;
end;
$$;

create trigger trg_post_likes_count after insert or delete on post_likes
  for each row execute function posts_track_likes();
create trigger trg_comments_count after insert or delete on comments
  for each row execute function posts_track_comments();
