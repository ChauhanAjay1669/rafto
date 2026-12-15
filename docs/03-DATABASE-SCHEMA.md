# Rafto — Database Schema (PostgreSQL + Room Offline-First)

## 1. Sync & Multi-Tenancy Conventions

Every mutable business table includes:
- `id` (`UUID` / `TEXT` primary key generated client-side via `UUID.randomUUID()` for offline creation)
- `organization_id` (`UUID`, tenant boundary — supports 1 vehicle/driver today and multi-vehicle fleets later)
- `created_by` (`UUID` -> `profiles.id`)
- `sync_status` (Room-only: `SYNCED`, `PENDING_UPLOAD`, `CONFLICT`)
- `idempotency_key` (`TEXT` unique per client mutation to prevent duplicate entries on retry)
- `client_updated_at` (`BIGINT` epoch ms)
- `server_updated_at` (`TIMESTAMPTZ` / `BIGINT`)
- `is_deleted` (`BOOLEAN` soft delete for offline sync propagation)

---

## 2. Core Tables

### `organizations`
- `id` (UUID PK), `name` (TEXT), `owner_id` (UUID), `created_at`

### `profiles` (Users: Owner & Driver)
- `id` (UUID PK, matches `auth.users.id`)
- `organization_id` (UUID FK -> organizations)
- `role` (`OWNER` | `DRIVER`)
- `full_name`, `phone`, `email`, `preferred_language` (`en` | `hi`)
- `permissions_json` (JSONB: granular driver overrides, e.g. `can_view_all_trips`, `can_view_loans`, `can_edit_closed_day`, `can_share_gps`)

### `vehicles`
- `id` (UUID PK), `organization_id` (UUID)
- `registration_number` (TEXT UNIQUE per org), `brand`, `model`, `category`
- `engine_number`, `chassis_number`
- `registration_date`, `purchase_date` (DATE/epoch)
- `purchase_price`, `down_payment`, `loan_amount` (NUMERIC/DOUBLE)
- `loan_provider`, `interest_rate`, `loan_tenure_months`, `monthly_emi`
- `current_odometer` (BIGINT)
- `photo_uris` (JSON array of storage paths)
- `is_active` (BOOLEAN)

### `drivers`
- `id` (UUID PK), `organization_id` (UUID), `profile_id` (UUID nullable FK -> profiles)
- `name`, `mobile`, `address`, `licence_number`, `licence_expiry`
- `assigned_vehicle_id` (UUID nullable FK -> vehicles)
- `joining_date`, `monthly_salary`, `advance_balance`, `is_active`

### `driver_attendance`
- `id` (UUID PK), `organization_id`, `driver_id`, `vehicle_id`
- `attendance_date` (DATE), `check_in_time`, `check_out_time`, `working_hours`, `status` (`PRESENT` | `ABSENT` | `HALF_DAY`), `notes`

### `driver_salary_ledger`
- `id` (UUID PK), `organization_id`, `driver_id`
- `entry_date`, `entry_type` (`SALARY` | `ADVANCE` | `ADVANCE_DEDUCTION` | `BONUS`), `amount`, `payment_method`, `notes`

### `customers`
- `id` (UUID PK), `organization_id`
- `name`, `mobile`, `address`, `business_name`, `payment_due_date`, `notes`

### `trips`
- `id` (UUID PK), `organization_id`, `vehicle_id`, `driver_id`, `customer_id`
- `trip_code` (TEXT, e.g. `TRP-20261215-001`), `trip_date`
- `start_time`, `end_time`
- `pickup_location`, `destination`
- `pickup_lat`, `pickup_lng`, `dest_lat`, `dest_lng` (nullable)
- `customer_name`, `customer_contact` (denormalized snapshot + FK)
- `goods_type`, `goods_weight_kg`
- `freight_amount`, `advance_payment`, `remaining_payment` (remaining = freight - total_received_for_trip)
- `start_odometer`, `end_odometer`, `total_km`
- `status` (`PLANNED` | `STARTED` | `IN_PROGRESS` | `COMPLETED` | `CANCELLED`)
- `delivery_receipt_uri`, `notes`, `photo_uris`
- **Duplicate Guard:** Unique composite check on `(vehicle_id, trip_date, pickup_location, destination, freight_amount, start_time)` or explicit user override confirmation.

### `fuel_logs`
- `id` (UUID PK), `organization_id`, `vehicle_id`, `driver_id`, `trip_id` (nullable)
- `fuel_date`, `pump_name`, `litres`, `price_per_litre`, `total_amount`
- `odometer_reading` (BIGINT), `is_full_tank` (BOOLEAN)
- `payment_method` (`CASH` | `UPI` | `BANK_TRANSFER` | `OTHER`)
- `bill_photo_uri`, `notes`

### `cashbook_entries`
- `id` (UUID PK), `organization_id`, `vehicle_id`, `driver_id`, `trip_id` (nullable), `customer_id` (nullable)
- `entry_date`, `entry_type` (`INCOME` | `EXPENSE`)
- `category` (`TRIP_INCOME` | `ADVANCE_RECEIVED` | `REMAINING_FREIGHT` | `OTHER_INCOME` | `DIESEL` | `TOLL` | `PARKING` | `FOOD` | `LOADING_UNLOADING` | `REPAIR` | `MAINTENANCE` | `DRIVER_SALARY` | `INSURANCE` | `OTHER_EXPENSE`)
- `amount`, `payment_method` (`CASH` | `UPI` | `BANK_TRANSFER` | `OTHER`)
- `is_trip_settlement_part` (BOOLEAN — prevents double-counting when trip advance + remaining are reconciled)
- `bill_photo_uri`, `notes`

### `loans` & `emi_payments`
- `loans`: `id`, `organization_id`, `vehicle_id`, `finance_company`, `original_amount`, `interest_rate`, `rate_type` (`FIXED` | `FLOATING`), `tenure_months`, `emi_amount`, `emi_due_day`, `start_date`, `total_instalments`, `paid_instalments`, `lender_confirmed_balance` (nullable), `lender_confirmed_at` (nullable), `document_uris`
- `emi_payments`: `id`, `organization_id`, `loan_id`, `instalment_number`, `due_date`, `paid_date`, `amount_paid`, `principal_component`, `interest_component`, `payment_method`, `status` (`PENDING` | `PAID` | `OVERDUE`), `receipt_uri`

### `documents`
- `id` (UUID PK), `organization_id`, `vehicle_id` (nullable), `driver_id` (nullable)
- `doc_type` (`RC` | `INSURANCE` | `PUC` | `FITNESS` | `PERMIT` | `DRIVING_LICENCE` | `LOAN` | `TAX_RECEIPT` | `OTHER`)
- `title`, `doc_number`, `issue_date`, `expiry_date`, `file_uri`, `mime_type`, `reminder_days_before` (default 30)

### `maintenance_logs`
- `id` (UUID PK), `organization_id`, `vehicle_id`, `driver_id` (nullable)
- `service_date`, `service_type` (`ENGINE_OIL` | `TYRE` | `BATTERY` | `BRAKE` | `GENERAL_SERVICE` | `REPAIR` | `SPARE_PARTS`)
- `odometer_at_service`, `cost`, `spare_parts_details`, `service_centre_name`, `service_centre_phone`
- `next_service_date` (nullable), `next_service_odometer` (nullable), `bill_photo_uri`, `notes`

### `vehicle_checklists`
- `id` (UUID PK), `organization_id`, `vehicle_id`, `driver_id`, `trip_id` (nullable)
- `check_date`, `tyres_ok`, `brakes_ok`, `headlights_ok`, `indicators_ok`, `mirrors_ok`, `horn_ok`, `fuel_ok`, `engine_ok`, `documents_ok`
- `issues_reported`, `issue_photo_uris`, `overall_status` (`PASS` | `ISSUES_FOUND`)

### `gps_points` & `trip_routes`
- `gps_points`: `id`, `organization_id`, `trip_id`, `vehicle_id`, `driver_id`, `latitude`, `longitude`, `speed_mps`, `accuracy_m`, `recorded_at`
- `trip_routes`: `trip_id` PK, `estimated_distance_km`, `actual_distance_km`, `polyline_encoded`

### `daily_closings`
- `id` (UUID PK), `organization_id`, `vehicle_id` (nullable = all), `closing_date`
- `closed_by`, `role`, `total_trips`, `total_km`, `total_trip_income`, `total_advance`, `total_remaining`, `diesel_expense`, `toll_parking_expense`, `other_expense`, `cash_received`, `online_received`, `cash_expense`, `operating_balance`, `is_locked`, `correction_note`, `pdf_uri`

### `reminders`
- `id` (UUID PK), `organization_id`, `target_role` (`OWNER` | `DRIVER` | `BOTH`), `category`, `title`, `due_date`, `is_enabled`, `days_before`, `related_entity_id`

---

## 3. Deterministic Calculation Rules

1. **Cash vs Bank/UPI Balance:**
   - `Cash Balance = SUM(INCOME where method = CASH) - SUM(EXPENSE where method = CASH)`
   - `Bank/UPI Balance = SUM(INCOME where method IN (UPI, BANK_TRANSFER)) - SUM(EXPENSE where method IN (UPI, BANK_TRANSFER))`
2. **No Double Counting Advances & Final Payments:**
   - Creating a Trip with `advance_payment > 0` creates **one** `ADVANCE_RECEIVED` cashbook entry linked to `trip_id`.
   - Recording a subsequent payment creates a `REMAINING_FREIGHT` cashbook entry linked to `trip_id`.
   - `trip.remaining_payment = trip.freight_amount - SUM(cashbook_entries INCOME linked to trip_id)`.
   - Total business income sums `cashbook_entries` (`INCOME`), never `trips.freight_amount + cashbook_entries.INCOME`.
3. **Reliable Mileage Calculation:**
   - Requires at least two fuel logs with valid monotonically increasing `odometer_reading` and `is_full_tank = true` (or explicit distance interval between consecutive full-tank fills).
   - If fewer than 2 valid full-tank records exist, display `"Insufficient full-tank data for reliable mileage"` instead of fabricating a number.
4. **Loan Balance Distinction:**
   - `estimated_outstanding` = computed amortization schedule from `original_amount`, `interest_rate`, `paid_instalments`.
   - `lender_confirmed_balance` = explicitly entered by owner from bank/NBFC statement, displayed with its confirmation date.
