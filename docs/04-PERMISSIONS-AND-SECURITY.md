# Rafto — Permissions (RBAC) & Security Architecture

## 1. Owner vs Driver Permission Matrix

| Capability | Owner | Driver (Default) | Owner-Grantable Override |
|---|---|---|---|
| Business Dashboard (All Vehicles, Net Profit, Balances) | Allow | Deny | No |
| Driver Dashboard (Assigned Vehicle, Duty, Today's Trips) | View | Allow | — |
| Vehicle CRUD & Purchase/Loan Details | Allow | View basic info only | No |
| Trip CRUD (All Vehicles) | Allow | Deny | `can_view_all_trips` |
| Assigned Trip Start / Complete / Update Status | Allow | Allow | — |
| Add Fuel & Trip Expenses | Allow | Allow | — |
| View Complete Cashbook / Bank & Cash Balances | Allow | Deny | No |
| Customer Database (Full Ledger & Due Dates) | Allow | Assigned customers only | `can_view_all_customers` |
| Share Customer WhatsApp Statement | Allow | Deny | `can_share_statements` |
| Driver Management, All Salaries & Advances | Allow | Own profile/salary only | No |
| Loan & EMI Management | Allow | Deny | `can_view_loans` |
| Documents Vault (Vehicle Docs) | Allow (Full) | View vehicle docs | — |
| Maintenance Logs & Reminders | Allow | View & Report Issues | — |
| Pre-Trip Checklist | View/Audit | Submit & View | — |
| Live GPS Viewing | Active authorized trips | Share own when on trip | `can_share_gps` |
| Daily Closing | Review, Lock, Correct | Submit own day summary | `can_edit_closed_day` |
| Business Reports (P&L, Yearly, EMI) | Allow | Personal trips/expenses only | No |
| AI Assistant | Full business context | Scoped to driver's own trips/fuel/expenses | — |

---

## 2. Supabase Row-Level Security (RLS)

All tables in PostgreSQL enable `ALTER TABLE ... ENABLE ROW LEVEL SECURITY;`.
- Helper function `auth.org_id()` resolves `profiles.organization_id` for `auth.uid()`.
- Helper function `auth.is_owner()` checks `profiles.role = 'OWNER'`.
- **Owner Policy:** `organization_id = auth.org_id() AND auth.is_owner()` -> full `SELECT, INSERT, UPDATE, DELETE`.
- **Driver Policy:**
  - `trips`, `fuel_logs`, `cashbook_entries`, `vehicle_checklists`, `gps_points`: `organization_id = auth.org_id() AND (driver_id = auth.driver_id() OR created_by = auth.uid())`.
  - `loans`, `emi_payments`, `daily_closings` (org-wide): **Blocked** for drivers at DB level unless `permissions_json` explicitly permits.
  - `vehicles`, `documents`: `SELECT` allowed for `assigned_vehicle_id`.

---

## 3. Security & Privacy Controls

1. **Zero Secrets in APK:** Gemini / Groq API keys live strictly in Supabase Edge Function secrets (`GEMINI_API_KEY`, `GROQ_API_KEY`), never in `BuildConfig` or Android source.
2. **Local Storage Security:** Auth tokens stored in `EncryptedSharedPreferences` backed by Android Keystore (`MasterKey.AES256_GCM`).
3. **GPS Privacy & Background Location:**
   - Prominent in-app disclosure before requesting `ACCESS_FINE_LOCATION` and `ACCESS_BACKGROUND_LOCATION`.
   - Foreground Service (`FOREGROUND_SERVICE_TYPE_LOCATION`) with persistent notification (`"Rafto: Trip GPS Tracking Active"` + `"Stop Tracking"` action).
   - Auto-stops immediately when trip status transitions to `COMPLETED` or `CANCELLED`.
4. **Account Lifecycle:** Full Logout (clears local session + optional offline cache wipe) and Account Deletion (triggers Edge Function to delete user & cascade/anonymize per retention rules).
