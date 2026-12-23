\set ON_ERROR_STOP on
\set a '''00000000-0000-0000-0000-00000000000a'''
\set b '''bbbbbbbb-0000-0000-0000-00000000000b'''
insert into auth.users values (:a),(:b);
create function public.must_fail(q text) returns void language plpgsql as $$
begin begin execute q; exception when others then return; end; raise exception 'should fail: %', q; end $$;
set role authenticated;
set test.uid = :a;
insert into posts(id,author_id,body) values ('11111111-1111-1111-1111-111111111111',:a,'hi');
select publish_post('11111111-1111-1111-1111-111111111111');
select must_fail('update posts set like_count=999');
select must_fail($$insert into posts(author_id,body) values ('bbbbbbbb-0000-0000-0000-00000000000b','x')$$);
set test.uid = :b;
insert into follows values (:b,:a);
insert into likes values (:b,'11111111-1111-1111-1111-111111111111');
insert into comments(post_id,author_id,body) values ('11111111-1111-1111-1111-111111111111',:b,'yo');
select must_fail($$insert into likes select * from likes$$);
select must_fail($$insert into follows values ('bbbbbbbb-0000-0000-0000-00000000000b','bbbbbbbb-0000-0000-0000-00000000000b')$$);
do $$ begin
  assert (select like_count=1 and comment_count=1 from posts), 'post counts';
  assert (select follower_count=1 and post_count=1 from profiles where id::text like '%a'), 'profile counts';
end $$;
set test.uid = :a;
insert into blocks values (:a,:b);
set test.uid = :b;
do $$ begin
  assert (select count(*)=0 from posts), 'blocked user sees posts';
  assert (select following_count=0 from profiles where id=auth.uid()), 'follow not removed';
end $$;
select must_fail($$insert into follows values ('bbbbbbbb-0000-0000-0000-00000000000b','00000000-0000-0000-0000-00000000000a')$$);
\echo ALL TESTS PASSED
