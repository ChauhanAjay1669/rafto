# Rafto — Application Testing & Build Report

## 1. Unit Tests (`:app:testDebugUnitTest`)

Executed via Gradle 9.3.1 (`testDebugUnitTest --no-daemon`) on `BusinessCalculatorsTest`:

- **Total Tests:** 4
- **Passed:** 4
- **Failed:** 0
- **Skipped:** 0

| Test Case | Module | Status |
|---|---|---|
| `cashbook_separates_cash_and_bank_upi_balances` | Cashbook Calculator | Passed |
| `mileage_requires_two_full_tank_logs_and_rejects_incomplete_data` | Fuel & Mileage Calculator | Passed |
| `duplicate_trip_detector_flags_matching_same_day_trip` | Trip Duplicate Guard | Passed |
| `loan_amortization_calculates_emi_and_remaining_balance` | Loan & EMI Calculator | Passed |

## 2. APK Builds

- **Debug APK (`:app:assembleDebug`):** `BUILD SUCCESSFUL`
  - Path: `android/app/build/outputs/apk/debug/app-debug.apk` (20,875,023 bytes)
- **Release APK (`:app:assembleRelease` + R8 + Lint Vital):** `BUILD SUCCESSFUL`
  - Path: `android/app/build/outputs/apk/release/app-release-unsigned.apk` (2,185,066 bytes)
  - Note: Unsigned release APK ready for keystore signing (`jarsigner` / `apksigner` or Android Studio Generate Signed APK).

## 3. Security & Architecture Verification

- Zero AI or Supabase service-role keys embedded in Android source or `BuildConfig`.
- `backend/supabase/.env` excluded from Git via `.gitignore`.
- Demo Mode (`isDemo = true`) strictly isolated from real business records.
