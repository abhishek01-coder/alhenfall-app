alter table public.posts add column if not exists title text not null default '' check (char_length(title)<=120),
  add column if not exists community text not null default 'General' check (char_length(community)<=40),
  add column if not exists images text[] not null default '{}' check (cardinality(images)<=9);
grant insert (title, community, images), update (title, community, images) on public.posts to authenticated;

create or replace function public.publish_post(p uuid) returns void language plpgsql security definer set search_path='' as $$
begin
  update public.posts set status='published', published_at=now()
  where id=p and author_id=auth.uid() and status='draft' and deleted_at is null and (btrim(body)<>'' or cardinality(images)>0);
  if not found and not exists(select 1 from public.posts where id=p and author_id=auth.uid() and status='published')
  then raise exception 'cannot publish'; end if;
end $$;

create table if not exists public.notifications (
  id bigint generated always as identity primary key,
  recipient_id uuid not null references public.profiles on delete cascade,
  actor_id uuid not null references public.profiles on delete cascade,
  type text not null, post_id uuid references public.posts on delete cascade,
  dedupe text not null unique, created_at timestamptz not null default now());
create table if not exists public.check_ins (
  user_id uuid not null references public.profiles on delete cascade,
  day date not null default current_date, primary key (user_id, day));
create table if not exists public.reports (
  id bigint generated always as identity primary key,
  reporter_id uuid not null references public.profiles on delete cascade,
  post_id uuid not null references public.posts on delete cascade,
  created_at timestamptz not null default now(), unique (reporter_id, post_id));

create or replace function public.notify() returns trigger language plpgsql security definer set search_path='' as $$
declare r uuid; a uuid; p uuid; k text;
begin
  if tg_table_name='follows' then r:=new.followee_id; a:=new.follower_id; k:='follow';
  elsif tg_table_name='likes' then a:=new.user_id; p:=new.post_id; k:='like';
  else a:=new.author_id; p:=new.post_id; k:='comment'; end if;
  if r is null then select author_id into r from public.posts where id=p; end if;
  if r<>a then
    insert into public.notifications(recipient_id,actor_id,type,post_id,dedupe)
    values (r,a,k,p, concat_ws(':',k,r,a,p, case when k='comment' then to_jsonb(new)->>'id' end))
    on conflict do nothing;
  end if;
  return null;
end $$;
drop trigger if exists n on public.follows; create trigger n after insert on public.follows for each row execute function public.notify();
drop trigger if exists n on public.likes; create trigger n after insert on public.likes for each row execute function public.notify();
drop trigger if exists n on public.comments; create trigger n after insert on public.comments for each row execute function public.notify();

alter table public.notifications enable row level security;
alter table public.check_ins enable row level security;
alter table public.reports enable row level security;
revoke all on public.notifications, public.check_ins, public.reports from anon, authenticated;
grant select on public.notifications, public.check_ins to authenticated;
grant insert (user_id) on public.check_ins to authenticated;
grant insert (reporter_id, post_id) on public.reports to authenticated;
drop policy if exists r on public.notifications;
create policy r on public.notifications for select using (recipient_id=auth.uid() and not public.is_blocked(actor_id));
drop policy if exists a on public.check_ins;
create policy a on public.check_ins using (user_id=auth.uid()) with check (user_id=auth.uid());
drop policy if exists i on public.reports;
create policy i on public.reports for insert with check (reporter_id=auth.uid());

insert into storage.buckets (id,name,public,file_size_limit,allowed_mime_types)
values ('post-images','post-images',true,5242880,array['image/jpeg']) on conflict (id) do nothing;
drop policy if exists post_images_own on storage.objects;
create policy post_images_own on storage.objects for all to authenticated
  using (bucket_id='post-images' and (storage.foldername(name))[1]=auth.uid()::text)
  with check (bucket_id='post-images' and (storage.foldername(name))[1]=auth.uid()::text);
