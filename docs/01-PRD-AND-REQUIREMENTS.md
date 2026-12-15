# Rafto — Product Requirements Document (PRD)

**App Name:** Rafto  
**Tagline / Vision:** One App. Complete Vehicle Management. Complete Transport Business.  
**Platform:** Android (minSdk 26 / Android 8.0, targetSdk 35 / Android 15)  
**Primary Languages:** English (`en`) and Hindi (`hi`), with Hinglish support in the AI Assistant  
**Target Users:** Goods vehicle owners, commercial vehicle drivers, small transport business owners, and future multi-vehicle fleet operators.

---

## 1. Core Principles & Non-Negotiable Rules

1. **Real Business Records Only:** Never fabricate or pre-populate fake financial/trip/customer records as live business data.
2. **Explicit Demo Mode:** An optional, clearly badged **Demo Mode** (`isDemoMode = true`) may load sample data into an isolated in-memory/demo namespace so users can explore the UI without polluting real records. Exiting Demo Mode clears or isolates demo records completely.
3. **Deterministic Financial Truth:** All totals (daily income, expenses, cash vs bank/UPI balance, trip profit, average mileage, pending customer balances, estimated vs lender-confirmed loan balances) are computed deterministically by Kotlin domain calculators and SQL views — never hallucinated by AI.
4. **Offline-First & Idempotent Sync:** Trips, fuel logs, expenses, odometer updates, and checklists work offline in Room DB and sync via WorkManager using `client_id` + `idempotency_key` to prevent duplicates.
5. **Multi-Vehicle & Multi-Driver Ready:** Every core entity (`trips`, `fuel_logs`, `cashbook_entries`, `maintenance_logs`, `documents`, `loans`, `checklists`, `gps_tracks`) carries `organization_id`, `vehicle_id`, and `driver_id` foreign keys from day one.
6. **Strict Role-Based Access Control (RBAC):** Owners see the full business; drivers see only their assigned vehicle, assigned trips/customers, personal attendance/salary, and expenses/fuel they log (unless the owner explicitly grants additional permissions).

---

## 2. Functional Modules

| # | Module | Owner Access | Driver Access | Key Capabilities |
|---|--------|-------------|--------------|------------------|
| 1 | **Auth & Roles** | Full | Restricted | Email/Phone OTP or Password via Supabase Auth, role-based routing, permission toggles per driver, session & account deletion |
| 2 | **Vehicles** | Full CRUD | View assigned | RC, brand/model/category, engine/chassis, purchase/loan summary, odometer, photos, multi-vehicle switcher |
| 3 | **Daily Trips** | Full CRUD | Start/End/Update assigned | Multiple trips/day, Planned/Started/In Progress/Completed/Cancelled, freight/advance/remaining, odometer km, trip profit, duplicate prevention |
| 4 | **Fuel & Mileage** | Full CRUD | Add & view own | Litres, rate, total, pump, odometer, bill photo, payment method; reliable full-to-full / interval mileage (flags incomplete records instead of guessing) |
| 5 | **Cashbook (Income/Expense)** | Full CRUD | Add expense/receipt | Separate **Cash** vs **Bank/UPI** balances; avoids double-counting trip advances & final settlements; daily/weekly/monthly net profit |
| 6 | **Customers** | Full CRUD | View assigned | Ledger, total trips, freight, received, pending, due dates, WhatsApp payment statement & reminder sharing |
| 7 | **Drivers** | Full CRUD | View own profile/salary | Profile, licence & expiry, assigned vehicle, salary & advances, daily attendance & duty hours, trip/expense history |
| 8 | **EMI & Loans** | Full CRUD | No access (unless permitted) | Fixed & floating interest rates, EMI calendar, paid/remaining instalments, estimated vs lender-confirmed balance distinction |
| 9 | **Documents** | Full CRUD | View vehicle docs | RC, Insurance, PUC, Fitness, Permit, DL, Loan, Tax PDFs/images; search; configurable expiry notifications |
| 10 | **Maintenance** | Full CRUD | View/report issues | Oil, tyres, battery, brakes, servicing, repairs, spare parts, service centre, bills; date & km next-service reminders |
| 11 | **Daily Checklist** | View/Audit | Submit pre-trip | 9-point pre-trip check (Tyres, Brakes, Headlights, Indicators, Mirrors, Horn, Fuel, Engine, Documents) + issue photo reporting |
| 12 | **GPS & Maps (Modular)** | View active trip | Start/Stop with consent | OpenStreetMap (`osmdroid`) + Android Location Services + configurable OSRM routing; foreground notification indicator; strict consent |
| 13 | **AI Assistant** | Full | Scoped to driver data | Hindi/English/Hinglish text & voice input, bill OCR extraction, confirmation dialog before saving, Gemini default + Groq adapter via backend proxy |
| 14 | **Reminders & Notifications** | Full | Trip/Checklist/DL | Local WorkManager + NotificationCompat alerts (and FCM-ready hooks) for EMI, docs, service, pending trips, payments |
| 15 | **Daily Closing** | Review & Lock | Submit own summary | End-of-day reconciliation: trips, km, income, advances, expenses, cash vs online, operating balance, PDF export, authorized correction log |
| 16 | **Reports & Analytics** | Full | Personal trips/expenses | Daily/Weekly/Monthly/Yearly, Trip/Vehicle/Driver/Customer/Fuel/Expense/P&L/EMI/Outstanding; PDF, Excel (`.xlsx`/CSV), WhatsApp share |
| 17 | **Security & Backup** | Full | Own account | Encrypted prefs, Supabase RLS, JSON/ZIP cloud backup & restore, account logout & deletion |

---

## 3. Non-Functional Requirements

- **Performance:** Cold start < 2s; offline list queries < 100ms via Room Flow/Paging.
- **Reliability:** Zero data loss on app kill or network drop; conflict resolution (`server_updated_at` vs `client_updated_at` + audit log).
- **Accessibility & UX:** Clean Blue (`#1565C0`) & White (`#FFFFFF`) Material 3 theme + full Dark Mode, 48dp+ touch targets, instant Hindi/English toggle without app restart.
- **Security:** Zero AI or Supabase service-role keys in APK; HTTPS/TLS only; Android Keystore-backed `EncryptedSharedPreferences` for session tokens.
