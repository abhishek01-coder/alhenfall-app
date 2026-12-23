# Architecture, dependencies and plan

## Architecture
```mermaid
flowchart LR
  UI[Compose screens] --> VM[ViewModels] --> UC[Domain: models, use cases]
  UC --> R[Repositories]
  R --> Room[(Room / DataStore)]
  R --> SB[Supabase: Auth, PostgREST, Storage, Functions]
  SB --> PG[(Postgres + RLS)]
  SB -->|one-time upload URL| CF[Cloudflare Stream]
  R -->|direct video upload| CF
  CF -->|signed webhook| SB
  SB --> FCM[Firebase Cloud Messaging] --> UI
```

## Project layout
One Gradle module to start, split by package. Your tree had both `features/` and `ui/screens/`; screens live only in `features/`.
```
app/src/main/java/<package>/
  core/   designsystem, navigation, network, database, common
  domain/ model, repository (interfaces), usecase
  data/   remote, local, repository (implementations), mapper
  features/ auth, home, explore, createpost, postdetail, profile,
            follows, notifications, settings, moderation
  media/  image processing, uploaders, player
  workers/
supabase/ migrations, functions, tests, seed.sql (development only)
docs/
```

## Dependencies
| Item | Choice | Note |
|---|---|---|
| Android Gradle Plugin | 9.5.x | built-in Kotlin |
| Gradle | 9.9.4 | check against AGP at setup |
| Kotlin | 2.4.21 proposed | 2.5.0 came out Dec 2; move once KSP and Hilt are confirmed compatible |
| SDK | compile 37 or 36, target 36, min 26 | Play requires target 36 |
| supabase-kt | 3.9.0 | v4 is alpha and changes the Maven group to `io.supabase` |
| Compose BOM, Material 3, Navigation Compose, Hilt, Room, DataStore, WorkManager, Coil, Media3, Paging, Firebase BoM | latest stable | exact versions not yet checked; pin in `libs.versions.toml` at Stage 5 |
| Tests | JUnit, coroutines-test, Turbine, Compose UI test, pgTAP | |

## Media flow
- **Images:** resize to max 2048px, re-encode (strips location EXIF), make a 480px thumbnail, upload to `post-media/<user_id>/<post_id>/`.
- **Video:** `create-video-upload` Edge Function checks auth and quota, then returns a one-time resumable (tus) URL. A signed webhook marks the video ready.
- **Publishing:** create a draft post with a client-generated UUID, upload media in WorkManager, then call `publish_post`. Retries reuse the UUID, so no duplicates.
- **Proposed limits:** 9 images of 10 MB each, or 1 video up to 3 minutes and 200 MB.

## Edge Functions
`create-video-upload`, `stream-webhook`, `send-push`, `delete-account`, `cleanup-media`, `moderate`.

## Costs and accounts you need
- Supabase project, Firebase project, Cloudflare account with a Stream subscription, Google Play developer account.
- Stream is paid: about $5 per 1,000 minutes stored and $1 per 1,000 minutes delivered. Player preloading counts as delivery, so the feed shows thumbnails only.

## Play release requirements to plan for
- In-app account deletion plus a web page for requesting it.
- Terms acceptance, reporting and blocking for user content.
- A hosted privacy policy (**needs legal review**) and Data safety form.
- A new personal developer account may need a closed test before production release.

## Build environment
The environment used for this plan has no Android SDK and cannot reach Google Maven, Maven Central or Gradle. **Android code cannot be compiled or tested here.** Options: GitHub Actions builds every push (recommended), or you build in Android Studio and send back the errors. SQL migrations and access policies can likely be tested here with a local Postgres, with Supabase's auth schema stubbed; this still has to be repeated on a real Supabase project.

## Progress
- [x] 1 Inspect references (no existing source files, only a folder outline)
- [x] 2 Specification and screen inventory (draft, awaiting your approval)
- [x] 3 Database and security design (draft, awaiting your approval)
- [ ] 4 Migrations and backend
- [ ] 5 Android foundation and navigation
- [ ] 6 Auth and profiles
- [ ] 7 Follows and blocks
- [ ] 8 Posts and uploads
- [ ] 9 Likes, comments, bookmarks
- [ ] 10 Feeds and search
- [ ] 11 Notifications
- [ ] 12 Moderation and settings
- [ ] 13 Testing and performance
- [ ] 14 Release and documentation

**Next task (Stage 4):** write `supabase/migrations/*.sql` from document 03, add pgTAP tests for every policy, then the Edge Functions.
