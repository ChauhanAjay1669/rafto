# Rafto — Application Architecture & External API Analysis

## 1. Android Modular Clean Architecture

- **UI Layer:** Jetpack Compose + Material 3 + Navigation Compose (`Home`, `Trips`, `Expenses`, `AI`, `Profile`) + ViewModels (`StateFlow` + unidirectional UI events).
- **Domain Layer:** Pure Kotlin use-cases and deterministic calculators (`CashbookCalculator`, `MileageCalculator`, `TripProfitCalculator`, `LoanAmortizationCalculator`, `DuplicateTripDetector`, `RbacGuard`).
- **Data Layer:**
  - **Local:** Room Database (`RaftoDatabase`) as single source of truth for offline-first UI.
  - **Remote:** Supabase Kotlin / REST client (`SupabaseRemoteDataSource`) + WorkManager `SyncWorker` for background bi-directional sync.
  - **Storage:** Local file cache + Supabase Storage (`documents`, `receipts`, `vehicle-photos`).
  - **Exports:** Android `PdfDocument` for Daily Closing & Business PDFs; Apache POI / OpenXML `.xlsx` (or structured XML SpreadsheetML `.xlsx` generator) for Excel exports; `Intent.ACTION_SEND` for WhatsApp sharing.
  - **Maps (Modular):** `:feature:maps` interface `GpsTrackingEngine` backed by `osmdroid` + `FusedLocationProviderClient` (can be toggled or swapped without touching core trip/business modules).

---

## 2. Backend & AI Proxy Architecture (Supabase)

- **Supabase Auth:** Email/Phone + Password, JWT with `user_id`.
- **Supabase PostgreSQL:** Relational schema with RLS policies enforcing Owner/Driver boundaries.
- **Supabase Edge Functions (Deno/TypeScript):**
  1. `ai-assistant`: Authenticates caller JWT, reads **only** authorized deterministic summaries from PostgreSQL for that user's role/org, routes prompt/audio/bill-image to configurable AI provider (`AI_PROVIDER=gemini|groq`), returns structured JSON (`reply_text`, `language`, `proposed_action` for user confirmation).
  2. `delete-account`: Securely deletes user account and associated data on request.

---

## 3. External APIs, Free-Tier Limits & Commercial Notes

> **Important:** Free tiers and public endpoints are subject to provider rate limits and terms of service. Rafto never promises unlimited free hosting, maps, AI, or storage.

| Service | Purpose | Free-Tier / Quota Reality | Commercial & Scaling Notes |
|---|---|---|---|
| **Supabase** | Auth, Postgres DB, Storage, Edge Functions | Free tier: 500 MB DB, 1 GB file storage, 50K MAUs, 500K Edge Function invocations/mo; projects pause after 7 days inactivity on free tier | Upgrade to Pro (\$25/mo) for production fleet workloads & no auto-pause |
| **Google Gemini API** | Default AI Assistant (Chat, Hinglish parsing, Bill OCR) | Free tier has strict RPM/TPM/RPD limits and data-logging terms depending on plan | Configurable backend adapter; paid tier removes training-on-data & raises quotas; fallback message shown if quota exhausted |
| **Groq API** | Alternative fast LLM provider | Free tier has strict RPM/TPM rate limits | Swap via `AI_PROVIDER=groq` env var in Edge Function without rebuilding APK |
| **OpenStreetMap (`osmdroid`)** | Map tiles | Public `tile.openstreetmap.org` is volunteer-run and **prohibits heavy commercial app usage** | Tile URL is configurable (`BuildConfig` / remote config) to point to MapTiler, Stadia, or self-hosted tiles for commercial scale |
| **OSRM** | Route distance & polyline | Public `router.project-osrm.org` is demo-only, no SLA | Configurable routing URL; self-host OSRM or use commercial routing API in production |
| **Firebase Cloud Messaging (FCM)** | Push notifications | Free for standard messaging | Local `WorkManager` + `NotificationCompat` handles offline/scheduled reminders (EMI, docs, service) with zero external dependency |
