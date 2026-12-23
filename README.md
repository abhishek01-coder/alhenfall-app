# Community app

Status: Android shell and email sign-up/log-in added. Feeds, posting, profiles and notifications are not built.

To enable login: apply `supabase/migrations` to your Supabase project, then add repository **variables** `SUPABASE_URL` and `SUPABASE_ANON_KEY` (the public anon key only, never the service role key).

Done: core schema, row level security and tests (`supabase/`), design documents (`docs/`).
Next: notifications, reports, post media, storage policies, Edge Functions, then the Android project.

Setup: create a Supabase project and run `supabase db push`. Never run `supabase/tests/` against it.
