# Rafto — Setup & Deployment Guide

## 1. Backend Setup (Supabase)

1. Create a Supabase project at [supabase.com](https://supabase.com).
2. Run SQL migrations in order via the Supabase SQL Editor or CLI:
   - `backend/supabase/migrations/0001_initial_schema.sql`
   - `backend/supabase/migrations/0002_rls_policies.sql`
3. Deploy Edge Functions:
   ```bash
   supabase functions deploy ai-assistant
   supabase functions deploy delete-account
   ```
4. Set Edge Function secrets (never embed AI keys in the Android APK):
   ```bash
   supabase secrets set AI_PROVIDER=gemini GEMINI_API_KEY=<your_key>
   # Optional Groq adapter:
   supabase secrets set GROQ_API_KEY=<your_key>
   ```

## 2. Android Build & Configuration

1. Open `android/` in Android Studio or build via Gradle.
2. Set environment variables (or configure in CI) for cloud sync & AI proxy:
   - `RAFTO_SUPABASE_URL`
   - `RAFTO_SUPABASE_ANON_KEY`
3. Build Debug or Release APK:
   ```bash
   ./gradlew assembleDebug
   ./gradlew assembleRelease
   ```
4. For commercial deployment, replace `MAP_TILE_URL` and `OSRM_BASE_URL` in `app/build.gradle.kts` with a commercial map/routing provider.
