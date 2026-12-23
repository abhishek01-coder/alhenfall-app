# Database and security design (Stage 3)

## Relationships
```mermaid
erDiagram
  profiles ||--|| user_settings : has
  profiles ||--o{ device_tokens : registers
  profiles ||--o{ posts : writes
  topics |o--o{ posts : groups
  posts ||--o{ post_media : contains
  profiles ||--o{ follows : follows
  posts ||--o{ likes : receives
  posts ||--o{ comments : receives
  comments ||--o{ comments : replies
  posts ||--o{ bookmarks : saved_in
  profiles ||--o{ notifications : receives
  profiles ||--o{ blocks : blocks
  profiles ||--o{ reports : files
  reports ||--o{ moderation_actions : resolved_by
```

## Tables
All have `created_at`; editable ones have `updated_at`. IDs are UUIDs; join tables use composite primary keys.

| Table | Key columns | Constraints and delete behaviour |
|---|---|---|
| profiles | id (= auth.users.id), username citext, display_name, bio, avatar_path, follower_count, following_count, post_count, likes_received | username unique, `^[a-z0-9_]{3,20}$`; bio ≤ 160; cascades from auth user |
| user_settings | user_id PK, notify_follow, notify_like, notify_comment, notify_reply, notify_mention | cascade |
| device_tokens | id, user_id, token, last_seen_at | token unique; cascade |
| posts | id, author_id, topic_id, body, status (draft, processing, published, removed), like_count, comment_count, view_count, hot_score, published_at, deleted_at | body ≤ 5000; soft delete |
| post_media | id, post_id, type, position, storage_path, thumb_path, stream_uid, state, width, height, duration_s | unique (post_id, position); cascade |
| follows | follower_id, followee_id | PK both; no self-follow; cascade |
| likes | user_id, post_id | PK both; cascade |
| comments | id, post_id, author_id, parent_id, body, reply_count, deleted_at | body 1–1000; one reply level; soft delete keeps threads |
| bookmarks | user_id, post_id | PK both; cascade |
| notifications | id, recipient_id, actor_id, type, post_id, comment_id, dedupe_key, read_at | dedupe_key unique; cascade |
| blocks | blocker_id, blocked_id | PK both; no self-block; cascade |
| reports | id, reporter_id, post_id / comment_id / profile_id, reason, description, status, snapshot, reviewed_at, decision | exactly one target at creation; targets set null on delete |
| moderation_actions | id, report_id, moderator_id, action, note | append-only |

Additions beyond your 13: `topics` (the chips in R2/R4), `user_roles` (admin), `post_views` (one per user per post per day, for the eye counts), `push_outbox`, `rate_limits`, `media_deletion_queue`.

## Indexes
- `posts (author_id, published_at desc, id desc)`
- `posts (published_at desc, id desc)` and `(hot_score desc, id desc)`, published only
- `comments (post_id, parent_id, created_at, id)`
- `follows (followee_id)`, `likes (post_id)`, `blocks (blocked_id)`
- `notifications (recipient_id, created_at desc, id desc)`
- trigram indexes on `username`, `display_name`, `posts.body`

## Row Level Security
RLS is on for every table; anything not listed is denied. Version 1 requires sign-in to read.

| Table | Read | Write |
|---|---|---|
| profiles | signed in, not blocked either way | own row, **only** username, display_name, bio, avatar_path |
| posts | published and not blocked, or own | insert own draft; edit body/topic of own; delete via RPC |
| post_media | if the parent post is readable | own draft only; video state is server-only |
| comments | if post readable and no block | insert, edit, soft delete own |
| follows | signed in, not blocked | own rows as follower |
| likes | own rows | own rows, on readable posts |
| bookmarks, blocks, user_settings, device_tokens | own | own |
| notifications | recipient | recipient may set read_at only |
| reports | admins | insert own via RPC |
| moderation_actions, roles, queues, limits | admins or server only | server only |

RLS limits rows, not columns. Column grants stop users editing counts, status or scores.

## Functions and triggers
- **Triggers:** maintain counts; create profile and settings on sign-up; create notifications (skipping self, blocked and disabled types); remove follows both ways on block; queue files for deletion.
- **RPCs (transactional):** `publish_post`, `delete_post`, `create_comment` (parses mentions), `report_content`, `record_views`, `feed_following`, `feed_discover`, `search_posts`, `search_users`.
- `security definer` functions set an empty `search_path` and check `auth.uid()`.

## Feeds and pagination
Keyset cursors, 20 items per page.
- Following: `(published_at, id) < (cursor)`.
- Discover: `hot_score = log10(1 + likes + 2×comments) + published_epoch / 45000`, updated on engagement. Newer posts score higher, and 10× the engagement is worth about 12.5 hours. Scores can shift between pages, so the app de-duplicates by ID.

## Abuse limits (proposed)
Per user: 10 posts/hour, 30 comments/10 min, 60 follows/hour, 20 reports/day. Storage buckets restrict MIME type, size and owner folder. The server checks uploaded files before publishing.

## Account deletion
The `delete-account` function removes Stream videos and Storage files, then the auth user; rows cascade. Report snapshots and the audit log need a retention period (**legal review**).
