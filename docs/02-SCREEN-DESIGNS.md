# Rafto — Screen Designs & Navigation Architecture

## 1. Top-Level Navigation

### Primary Bottom Navigation (5 Tabs — Both Roles, Role-Adaptive Content)
1. **Home** (`home`) — Owner Business Dashboard OR Driver Duty Dashboard
2. **Trips** (`trips`) — Daily Trip List, Filters, Start/End Trip, Trip Detail & Profit
3. **Expenses** (`expenses`) — Digital Cashbook (Income/Expense, Cash vs Bank/UPI) + Fuel Quick-Tab
4. **AI Assistant** (`ai`) — Conversational Hindi/English/Hinglish AI + Voice + Bill Scanner + Confirmation Card
5. **Profile** (`profile`) — Role & Fleet Hub (Vehicles, Drivers, Customers, Loans/EMI, Docs, Maintenance, Reports, Daily Closing, Settings)

> **Design System:** Blue (`#1565C0`) & White (`#FFFFFF`) Material 3, Dark Mode (`#0F172A` surface), large 48dp+ touch targets, clear Hindi/English labels, Demo Mode banner when active.

---

## 2. Screen Inventory (All Screens)

### A. Auth & Onboarding
1. **Splash / Session Gate** — Checks Supabase session & offline cached role; routes to Auth or Home.
2. **Login / Sign Up Screen** — Email/Phone + Password, Role selector during registration (Owner creates Organization; Driver joins via invite/owner-created account), Language toggle (EN / HI), "Explore Demo Mode" button.
3. **Role & Permission Gate** — Enforces Owner vs Driver route guards.

### B. Home Tab
4. **Owner Dashboard**
   - Top bar: Active Vehicle Selector (supports multi-vehicle), Demo Mode badge (if active), Sync Status pill, Notification bell.
   - Today's KPI Cards: Today's Income, Today's Expenses, Cash Balance, Bank/UPI Balance.
   - Quick Actions Grid: `+ New Trip`, `+ Add Fuel`, `+ Add Expense`, `Daily Closing`, `Reports`.
   - Alerts Strip: Expiring Docs, Upcoming EMI, Pending Customer Payments, Service Due.
   - Active Trip Card (with live GPS indicator if driver is on trip).
5. **Driver Dashboard**
   - Assigned Vehicle Card (Reg No, Current Odometer).
   - Attendance Check-In / Check-Out button + Working Hours today.
   - Pre-Trip Checklist status badge (Required/Completed).
   - Active Trip Card (`Start Trip` / `Complete Trip` / `Update Status`).
   - Quick Actions: `+ Add Fuel`, `+ Add Expense`, `Daily Closing`.

### C. Trips Tab
6. **Trip List Screen** — Date filter, Status chips (`Planned`, `Started`, `In Progress`, `Completed`, `Cancelled`), Search by customer/route, Daily totals summary bar.
7. **Create / Edit Trip Screen** — Vehicle, Driver, Date, Pickup, Destination, Customer picker (or quick add), Goods type & weight, Freight, Advance, Starting Odometer, Notes, Duplicate-entry warning check.
8. **Trip Detail Screen** — Status timeline, Odometer start/end & Total KM, Freight/Advance/Remaining breakdown, Linked Trip Expenses, **Trip Net Profit** card, Delivery Receipt upload, GPS Route Map preview (modular).
9. **Pre-Trip Vehicle Checklist Screen** — 9-item toggle/issue checklist + photo capture for reported issues + submit.

### D. Expenses & Fuel Tab
10. **Cashbook & Fuel Hub** — Segmented toggle: `Cashbook` | `Fuel & Mileage`.
    - **Cashbook view:** Cash Balance card vs Bank/UPI Balance card, Daily/Weekly/Monthly filter, Income/Expense list with category badges, `+ Add Entry` FAB.
    - **Fuel view:** Average Mileage card (with reliability badge), Total Fuel Spend, Cost/KM, Fuel log list, `+ Add Diesel` FAB.
11. **Add / Edit Cashbook Entry Screen** — Type (Income / Expense), Category, Amount, Payment Method (Cash / UPI / Bank Transfer / Other), Linked Trip (optional), Date, Notes, Bill Photo.
12. **Add / Edit Fuel Log Screen** — Vehicle, Date, Petrol Pump, Litres, Price/Litre (auto-calculates Total), Odometer Reading (validates >= previous odometer), Full Tank toggle (for reliable mileage), Payment Method, Bill Photo.

### E. AI Assistant Tab
13. **AI Chat & Voice Screen** — Language chips (`English`, `हिंदी`, `Hinglish`), Quick prompt chips ("Mera is mahine ka profit batao", "Average mileage?", "Pending payments?"), Voice mic button (Android SpeechRecognizer), Bill photo attach button, Chat bubbles.
14. **AI Action Confirmation Sheet** — Shown whenever AI extracts an actionable record (fuel, expense, trip update, payment). Displays parsed fields with edit capability and explicit `Confirm & Save` / `Cancel` buttons.

### F. Profile & Business Modules Tab
15. **Profile & Module Hub** — User card (Role, Org, Sync status), Language Switcher (EN/HI), Dark Mode toggle, Backup/Restore, Logout, Delete Account, plus Grid of Business Modules:
    - **Vehicles** (Owner full, Driver view assigned)
    - **Customers** (Owner full, Driver view assigned)
    - **Drivers** (Owner full, Driver own salary/attendance)
    - **Loans & EMI** (Owner only, unless permitted)
    - **Documents** (Vault + Expiry Alerts)
    - **Maintenance** (Service Logs + Reminders)
    - **GPS & Map** (Live/Route Map + Nearby Pumps/Parking/Repair)
    - **Daily Closing** (EOD Reconciliation + PDF)
    - **Reports & Analytics** (Charts + PDF/Excel/WhatsApp Export)
    - **Reminders Settings**
16. **Vehicle List & Vehicle Detail/Form** — Full specs, purchase/loan summary, odometer, photos.
17. **Customer List & Customer Ledger Detail** — Trip history, total freight, received, pending, due date, "Share Statement on WhatsApp" button.
18. **Driver List & Driver Detail/Attendance/Salary** — Profile, DL expiry, assigned vehicle, attendance check-in/out log, salary & advance ledger, permission toggles.
19. **Loan & EMI Manager** — Loan cards, Fixed/Floating rate badge, Estimated vs Lender-Confirmed balance toggle, EMI calendar & payment history, Mark EMI Paid.
20. **Document Vault** — Search, category filter (RC, Insurance, PUC, Fitness, Permit, DL, Loan, Tax), upload PDF/Image, expiry countdown badge.
21. **Maintenance & Service Tracker** — Service logs (oil, tyre, battery, brake, repair), spare parts, service centre, next-service date/km reminder, monthly/yearly totals.
22. **GPS & Route Map Screen** — OpenStreetMap view, active trip route (OSRM), visible tracking indicator, Start/Stop tracking control, nearby search buttons (Petrol Pumps, Parking, Repair).
23. **Daily Closing Screen** — Auto-computed EOD summary (trips, km, income, advances, remaining, diesel, toll/parking, other, cash vs online, operating balance), "Export Daily PDF", "Lock / Close Day", Authorized Correction modal.
24. **Reports & Analytics Screen** — Period selector (Daily/Weekly/Monthly/Yearly), Report type selector (P&L, Trip, Vehicle, Driver, Customer, Fuel, Expense, EMI, Outstanding), visual bar/line charts, Export PDF, Export Excel (`.xlsx`), Share via WhatsApp.
25. **Settings, Backup & Security Screen** — Language, Theme, Reminder preferences, Cloud Backup / Restore JSON, Demo Mode toggle, Logout, Delete Account.
