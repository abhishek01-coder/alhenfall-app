# Community app

Status: run every file in `supabase/migrations` in order in the SQL Editor before using the app. Video, push notifications and moderation tools are not built.

To enable login: apply `supabase/migrations` to your Supabase project, then add repository **variables** `SUPABASE_URL` and `SUPABASE_ANON_KEY` (the public anon key only, never the service role key).

Done: core schema, row level security and tests (`supabase/`), design documents (`docs/`).
Next: notifications, reports, post media, storage policies, Edge Functions, then the Android project.

Setup: create a Supabase project and run `supabase db push`. Never run `supabase/tests/` against it.
