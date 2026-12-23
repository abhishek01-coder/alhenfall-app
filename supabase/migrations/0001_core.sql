create extension if not exists citext;

create table public.profiles (
  id uuid primary key references auth.users on delete cascade,
  username citext not null unique check (username::text ~ '^[a-z0-9_]{3,20}$'),
  display_name text not null default '' check (char_length(display_name) <= 40),
  bio text not null default '' check (char_length(bio) <= 160),
  avatar_path text,
  follower_count int not null default 0,
  following_count int not null default 0,
  post_count int not null default 0,
  created_at timestamptz not null default now()
);
create table public.posts (
  id uuid primary key default gen_random_uuid(),
  author_id uuid not null references public.profiles on delete cascade,
  body text not null default '' check (char_length(body) <= 5000),
  status text not null default 'draft' check (status in ('draft','published','removed')),
  like_count int not null default 0,
  comment_count int not null default 0,
  created_at timestamptz not null default now(),
  published_at timestamptz,
  deleted_at timestamptz
);
create index on public.posts (author_id, published_at desc, id desc);
create index on public.posts (published_at desc, id desc) where status='published' and deleted_at is null;

create table public.follows (
  follower_id uuid references public.profiles on delete cascade,
  followee_id uuid references public.profiles on delete cascade,
  created_at timestamptz not null default now(),
  primary key (follower_id, followee_id), check (follower_id <> followee_id)
);
create index on public.follows (followee_id);
create table public.blocks (
  blocker_id uuid references public.profiles on delete cascade,
  blocked_id uuid references public.profiles on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id), check (blocker_id <> blocked_id)
);
create table public.likes (
  user_id uuid references public.profiles on delete cascade,
  post_id uuid references public.posts on delete cascade,
  created_at timestamptz not null default now(),
  primary key (user_id, post_id)
);
create index on public.likes (post_id);
create table public.bookmarks (like public.likes including defaults,
  primary key (user_id, post_id),
  foreign key (user_id) references public.profiles on delete cascade,
  foreign key (post_id) references public.posts on delete cascade);
create table public.comments (
  id uuid primary key default gen_random_uuid(),
  post_id uuid not null references public.posts on delete cascade,
  author_id uuid not null references public.profiles on delete cascade,
  parent_id uuid references public.comments on delete cascade,
  body text not null check (char_length(body) between 1 and 1000),
  created_at timestamptz not null default now(),
  deleted_at timestamptz
);
create index on public.comments (post_id, parent_id, created_at, id);

create function public.is_blocked(other uuid) returns boolean
language sql stable security definer set search_path='' as $$
  select exists(select 1 from public.blocks
    where (blocker_id=auth.uid() and blocked_id=other)
       or (blocker_id=other and blocked_id=auth.uid())) $$;

create function public.on_new_user() returns trigger
language plpgsql security definer set search_path='' as $$
begin
  insert into public.profiles(id, username)
  values (new.id, 'user_'||substr(replace(new.id::text,'-',''),1,15));
  return new;
end $$;
create trigger new_user after insert on auth.users for each row execute function public.on_new_user();

create function public.sync_counts() returns trigger
language plpgsql security definer set search_path='' as $$
declare r record; d int;
begin
  if tg_op='DELETE' then r:=old; d:=-1; else r:=new; d:=1; end if;
  if tg_table_name='follows' then
    update public.profiles set follower_count=follower_count+d where id=r.followee_id;
    update public.profiles set following_count=following_count+d where id=r.follower_id;
  elsif tg_table_name='likes' then
    update public.posts set like_count=like_count+d where id=r.post_id;
  end if;
  return null;
end $$;
create trigger c after insert or delete on public.follows for each row execute function public.sync_counts();
create trigger c after insert or delete on public.likes for each row execute function public.sync_counts();

-- recount: covers insert, soft delete and cascades
create function public.recount() returns trigger
language plpgsql security definer set search_path='' as $$
declare r record;
begin
  if tg_op='DELETE' then r:=old; else r:=new; end if;
  if tg_table_name='comments' then
    update public.posts set comment_count=(select count(*) from public.comments
      where post_id=r.post_id and deleted_at is null) where id=r.post_id;
  else
    update public.profiles set post_count=(select count(*) from public.posts
      where author_id=r.author_id and status='published' and deleted_at is null) where id=r.author_id;
  end if;
  return null;
end $$;
create trigger c after insert or update of deleted_at or delete on public.comments for each row execute function public.recount();
create trigger c after update of status, deleted_at or delete on public.posts for each row execute function public.recount();

create function public.check_reply() returns trigger language plpgsql set search_path='' as $$
begin
  if new.parent_id is not null and not exists(select 1 from public.comments
     where id=new.parent_id and post_id=new.post_id and parent_id is null)
  then raise exception 'invalid parent'; end if;
  return new;
end $$;
create trigger reply before insert on public.comments for each row execute function public.check_reply();

create function public.on_block() returns trigger
language plpgsql security definer set search_path='' as $$
begin
  delete from public.follows where (follower_id=new.blocker_id and followee_id=new.blocked_id)
    or (follower_id=new.blocked_id and followee_id=new.blocker_id);
  return new;
end $$;
create trigger b after insert on public.blocks for each row execute function public.on_block();

create function public.publish_post(p uuid) returns void
language plpgsql security definer set search_path='' as $$
begin
  update public.posts set status='published', published_at=now()
  where id=p and author_id=auth.uid() and status='draft' and deleted_at is null and btrim(body)<>'';
  if not found and not exists(select 1 from public.posts where id=p and author_id=auth.uid() and status='published')
  then raise exception 'cannot publish'; end if;
end $$;
create function public.delete_post(p uuid) returns void
language sql security definer set search_path='' as $$
  update public.posts set deleted_at=now() where id=p and author_id=auth.uid() and deleted_at is null $$;
create function public.delete_comment(c uuid) returns void
language sql security definer set search_path='' as $$
  update public.comments set deleted_at=now(), body='[deleted]' where id=c and author_id=auth.uid() $$;

-- privileges: deny all, then grant per column
do $$ declare t text; begin
  foreach t in array array['profiles','posts','follows','blocks','likes','bookmarks','comments'] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('revoke all on public.%I from anon, authenticated', t);
    execute format('grant select on public.%I to authenticated', t);
  end loop;
  foreach t in array array['follows','blocks','likes','bookmarks'] loop
    execute format('grant insert, delete on public.%I to authenticated', t);
  end loop;
end $$;
grant update (username, display_name, bio, avatar_path) on public.profiles to authenticated;
grant insert (id, author_id, body), update (body) on public.posts to authenticated;
grant insert (id, post_id, author_id, parent_id, body), update (body) on public.comments to authenticated;
revoke execute on function public.publish_post, public.delete_post, public.delete_comment from public, anon;
grant execute on function public.publish_post, public.delete_post, public.delete_comment to authenticated;

create policy r on public.profiles for select using (not public.is_blocked(id));
create policy u on public.profiles for update using (id=auth.uid()) with check (id=auth.uid());
create policy r on public.posts for select using (author_id=auth.uid() and deleted_at is null
  or status='published' and deleted_at is null and not public.is_blocked(author_id));
create policy i on public.posts for insert with check (author_id=auth.uid());
create policy u on public.posts for update using (author_id=auth.uid() and deleted_at is null and status<>'removed');
create policy r on public.follows for select using (not public.is_blocked(follower_id) and not public.is_blocked(followee_id));
create policy i on public.follows for insert with check (follower_id=auth.uid() and not public.is_blocked(followee_id));
create policy d on public.follows for delete using (follower_id=auth.uid());
create policy a on public.blocks using (blocker_id=auth.uid()) with check (blocker_id=auth.uid());
create policy a on public.likes using (user_id=auth.uid()) with check (user_id=auth.uid()
  and exists(select 1 from public.posts p where p.id=post_id and p.status='published'));
create policy a on public.bookmarks using (user_id=auth.uid()) with check (user_id=auth.uid()
  and exists(select 1 from public.posts p where p.id=post_id and p.status='published'));
create policy r on public.comments for select using (not public.is_blocked(author_id)
  and exists(select 1 from public.posts p where p.id=post_id));
create policy i on public.comments for insert with check (author_id=auth.uid()
  and exists(select 1 from public.posts p where p.id=post_id and p.status='published'));
create policy u on public.comments for update using (author_id=auth.uid() and deleted_at is null);
