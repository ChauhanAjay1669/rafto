-- Rafto PostgreSQL Schema (Supabase)
-- Supports single vehicle/driver today and multi-vehicle fleet expansion

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Organizations
CREATE TABLE IF NOT EXISTS organizations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    owner_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 2. Profiles (Users: OWNER / DRIVER)
CREATE TABLE IF NOT EXISTS profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    role TEXT NOT NULL CHECK (role IN ('OWNER', 'DRIVER')),
    full_name TEXT NOT NULL,
    phone TEXT,
    email TEXT,
    preferred_language TEXT NOT NULL DEFAULT 'en' CHECK (preferred_language IN ('en', 'hi')),
    permissions_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 3. Vehicles
CREATE TABLE IF NOT EXISTS vehicles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES profiles(id),
    registration_number TEXT NOT NULL,
    brand TEXT NOT NULL,
    model TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'Goods Carrier',
    engine_number TEXT,
    chassis_number TEXT,
    registration_date DATE,
    purchase_date DATE,
    purchase_price NUMERIC(14,2) NOT NULL DEFAULT 0,
    down_payment NUMERIC(14,2) NOT NULL DEFAULT 0,
    loan_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    loan_provider TEXT,
    interest_rate NUMERIC(6,3) NOT NULL DEFAULT 0,
    loan_tenure_months INTEGER NOT NULL DEFAULT 0,
    monthly_emi NUMERIC(12,2) NOT NULL DEFAULT 0,
    current_odometer BIGINT NOT NULL DEFAULT 0,
    photo_uris JSONB NOT NULL DEFAULT '[]'::jsonb,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (organization_id, registration_number)
);

-- 4. Drivers
CREATE TABLE IF NOT EXISTS drivers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    profile_id UUID REFERENCES profiles(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES profiles(id),
    name TEXT NOT NULL,
    mobile TEXT NOT NULL,
    address TEXT,
    licence_number TEXT,
    licence_expiry DATE,
    assigned_vehicle_id UUID REFERENCES vehicles(id) ON DELETE SET NULL,
    joining_date DATE,
    monthly_salary NUMERIC(12,2) NOT NULL DEFAULT 0,
    advance_balance NUMERIC(12,2) NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 5. Driver Attendance
CREATE TABLE IF NOT EXISTS driver_attendance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    driver_id UUID NOT NULL REFERENCES drivers(id) ON DELETE CASCADE,
    vehicle_id UUID REFERENCES vehicles(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES profiles(id),
    attendance_date DATE NOT NULL,
    check_in_time TIMESTAMPTZ,
    check_out_time TIMESTAMPTZ,
    working_hours NUMERIC(5,2) NOT NULL DEFAULT 0,
    status TEXT NOT NULL CHECK (status IN ('PRESENT', 'ABSENT', 'HALF_DAY')),
    notes TEXT,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 6. Driver Salary & Advance Ledger
CREATE TABLE IF NOT EXISTS driver_salary_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    driver_id UUID NOT NULL REFERENCES drivers(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES profiles(id),
    entry_date DATE NOT NULL,
    entry_type TEXT NOT NULL CHECK (entry_type IN ('SALARY', 'ADVANCE', 'ADVANCE_DEDUCTION', 'BONUS')),
    amount NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    payment_method TEXT NOT NULL CHECK (payment_method IN ('CASH', 'UPI', 'BANK_TRANSFER', 'OTHER')),
    notes TEXT,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 7. Customers
CREATE TABLE IF NOT EXISTS customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES profiles(id),
    name TEXT NOT NULL,
    mobile TEXT NOT NULL,
    address TEXT,
    business_name TEXT,
    payment_due_date DATE,
    notes TEXT,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 8. Trips
CREATE TABLE IF NOT EXISTS trips (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    driver_id UUID REFERENCES drivers(id) ON DELETE SET NULL,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES profiles(id),
    trip_code TEXT NOT NULL,
    trip_date DATE NOT NULL,
    start_time TIMESTAMPTZ,
    end_time TIMESTAMPTZ,
    pickup_location TEXT NOT NULL,
    destination TEXT NOT NULL,
    pickup_lat DOUBLE PRECISION,
    pickup_lng DOUBLE PRECISION,
    dest_lat DOUBLE PRECISION,
    dest_lng DOUBLE PRECISION,
    customer_name TEXT NOT NULL,
    customer_contact TEXT,
    goods_type TEXT NOT NULL,
    goods_weight_kg NUMERIC(10,2) NOT NULL DEFAULT 0,
    freight_amount NUMERIC(12,2) NOT NULL DEFAULT 0,
    advance_payment NUMERIC(12,2) NOT NULL DEFAULT 0,
    remaining_payment NUMERIC(12,2) NOT NULL DEFAULT 0,
    start_odometer BIGINT NOT NULL DEFAULT 0,
    end_odometer BIGINT NOT NULL DEFAULT 0,
    total_km BIGINT NOT NULL DEFAULT 0,
    status TEXT NOT NULL CHECK (status IN ('PLANNED', 'STARTED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    delivery_receipt_uri TEXT,
    notes TEXT,
    photo_uris JSONB NOT NULL DEFAULT '[]'::jsonb,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 9. Fuel Logs
CREATE TABLE IF NOT EXISTS fuel_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    driver_id UUID REFERENCES drivers(id) ON DELETE SET NULL,
    trip_id UUID REFERENCES trips(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES profiles(id),
    fuel_date DATE NOT NULL,
    pump_name TEXT,
    litres NUMERIC(10,2) NOT NULL CHECK (litres > 0),
    price_per_litre NUMERIC(10,2) NOT NULL CHECK (price_per_litre > 0),
    total_amount NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
    odometer_reading BIGINT NOT NULL CHECK (odometer_reading >= 0),
    is_full_tank BOOLEAN NOT NULL DEFAULT TRUE,
    payment_method TEXT NOT NULL CHECK (payment_method IN ('CASH', 'UPI', 'BANK_TRANSFER', 'OTHER')),
    bill_photo_uri TEXT,
    notes TEXT,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 10. Cashbook Entries (Digital Cashbook)
CREATE TABLE IF NOT EXISTS cashbook_entries (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id UUID REFERENCES vehicles(id) ON DELETE SET NULL,
    driver_id UUID REFERENCES drivers(id) ON DELETE SET NULL,
    trip_id UUID REFERENCES trips(id) ON DELETE SET NULL,
    customer_id UUID REFERENCES customers(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES profiles(id),
    entry_date DATE NOT NULL,
    entry_type TEXT NOT NULL CHECK (entry_type IN ('INCOME', 'EXPENSE')),
    category TEXT NOT NULL,
    amount NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    payment_method TEXT NOT NULL CHECK (payment_method IN ('CASH', 'UPI', 'BANK_TRANSFER', 'OTHER')),
    is_trip_settlement_part BOOLEAN NOT NULL DEFAULT FALSE,
    bill_photo_uri TEXT,
    notes TEXT,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 11. Loans & EMI
CREATE TABLE IF NOT EXISTS loans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES profiles(id),
    finance_company TEXT NOT NULL,
    original_amount NUMERIC(14,2) NOT NULL,
    interest_rate NUMERIC(6,3) NOT NULL,
    rate_type TEXT NOT NULL DEFAULT 'FIXED' CHECK (rate_type IN ('FIXED', 'FLOATING')),
    tenure_months INTEGER NOT NULL,
    emi_amount NUMERIC(12,2) NOT NULL,
    emi_due_day INTEGER NOT NULL CHECK (emi_due_day BETWEEN 1 AND 31),
    start_date DATE NOT NULL,
    total_instalments INTEGER NOT NULL,
    paid_instalments INTEGER NOT NULL DEFAULT 0,
    lender_confirmed_balance NUMERIC(14,2),
    lender_confirmed_at DATE,
    document_uris JSONB NOT NULL DEFAULT '[]'::jsonb,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS emi_payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    loan_id UUID NOT NULL REFERENCES loans(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES profiles(id),
    instalment_number INTEGER NOT NULL,
    due_date DATE NOT NULL,
    paid_date DATE,
    amount_paid NUMERIC(12,2) NOT NULL DEFAULT 0,
    principal_component NUMERIC(12,2) NOT NULL DEFAULT 0,
    interest_component NUMERIC(12,2) NOT NULL DEFAULT 0,
    payment_method TEXT NOT NULL DEFAULT 'BANK_TRANSFER',
    status TEXT NOT NULL CHECK (status IN ('PENDING', 'PAID', 'OVERDUE')),
    receipt_uri TEXT,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 12. Documents
CREATE TABLE IF NOT EXISTS documents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id UUID REFERENCES vehicles(id) ON DELETE CASCADE,
    driver_id UUID REFERENCES drivers(id) ON DELETE CASCADE,
    created_by UUID NOT NULL REFERENCES profiles(id),
    doc_type TEXT NOT NULL,
    title TEXT NOT NULL,
    doc_number TEXT,
    issue_date DATE,
    expiry_date DATE,
    file_uri TEXT NOT NULL,
    mime_type TEXT NOT NULL DEFAULT 'application/pdf',
    reminder_days_before INTEGER NOT NULL DEFAULT 30,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 13. Maintenance Logs
CREATE TABLE IF NOT EXISTS maintenance_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    driver_id UUID REFERENCES drivers(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES profiles(id),
    service_date DATE NOT NULL,
    service_type TEXT NOT NULL,
    odometer_at_service BIGINT NOT NULL DEFAULT 0,
    cost NUMERIC(12,2) NOT NULL DEFAULT 0,
    spare_parts_details TEXT,
    service_centre_name TEXT,
    service_centre_phone TEXT,
    next_service_date DATE,
    next_service_odometer BIGINT,
    bill_photo_uri TEXT,
    notes TEXT,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 14. Daily Vehicle Checklists
CREATE TABLE IF NOT EXISTS vehicle_checklists (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    driver_id UUID NOT NULL REFERENCES drivers(id) ON DELETE CASCADE,
    trip_id UUID REFERENCES trips(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES profiles(id),
    check_date DATE NOT NULL,
    tyres_ok BOOLEAN NOT NULL DEFAULT TRUE,
    brakes_ok BOOLEAN NOT NULL DEFAULT TRUE,
    headlights_ok BOOLEAN NOT NULL DEFAULT TRUE,
    indicators_ok BOOLEAN NOT NULL DEFAULT TRUE,
    mirrors_ok BOOLEAN NOT NULL DEFAULT TRUE,
    horn_ok BOOLEAN NOT NULL DEFAULT TRUE,
    fuel_ok BOOLEAN NOT NULL DEFAULT TRUE,
    engine_ok BOOLEAN NOT NULL DEFAULT TRUE,
    documents_ok BOOLEAN NOT NULL DEFAULT TRUE,
    issues_reported TEXT,
    issue_photo_uris JSONB NOT NULL DEFAULT '[]'::jsonb,
    overall_status TEXT NOT NULL CHECK (overall_status IN ('PASS', 'ISSUES_FOUND')),
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 15. GPS Points (Modular)
CREATE TABLE IF NOT EXISTS gps_points (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    trip_id UUID NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    driver_id UUID NOT NULL REFERENCES drivers(id) ON DELETE CASCADE,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    speed_mps DOUBLE PRECISION NOT NULL DEFAULT 0,
    accuracy_m DOUBLE PRECISION NOT NULL DEFAULT 0,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 16. Daily Closings
CREATE TABLE IF NOT EXISTS daily_closings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id UUID REFERENCES vehicles(id) ON DELETE SET NULL,
    created_by UUID NOT NULL REFERENCES profiles(id),
    closing_date DATE NOT NULL,
    closed_by_name TEXT NOT NULL,
    closed_by_role TEXT NOT NULL,
    total_trips INTEGER NOT NULL DEFAULT 0,
    total_km BIGINT NOT NULL DEFAULT 0,
    total_trip_income NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_advance NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_remaining NUMERIC(12,2) NOT NULL DEFAULT 0,
    diesel_expense NUMERIC(12,2) NOT NULL DEFAULT 0,
    toll_parking_expense NUMERIC(12,2) NOT NULL DEFAULT 0,
    other_expense NUMERIC(12,2) NOT NULL DEFAULT 0,
    cash_received NUMERIC(12,2) NOT NULL DEFAULT 0,
    online_received NUMERIC(12,2) NOT NULL DEFAULT 0,
    cash_expense NUMERIC(12,2) NOT NULL DEFAULT 0,
    operating_balance NUMERIC(12,2) NOT NULL DEFAULT 0,
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    correction_note TEXT,
    pdf_uri TEXT,
    idempotency_key TEXT UNIQUE,
    client_updated_at BIGINT NOT NULL DEFAULT 0,
    server_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- Helpful Indexes
CREATE INDEX IF NOT EXISTS idx_trips_org_date ON trips(organization_id, trip_date DESC);
CREATE INDEX IF NOT EXISTS idx_fuel_org_vehicle ON fuel_logs(organization_id, vehicle_id, fuel_date DESC);
CREATE INDEX IF NOT EXISTS idx_cashbook_org_date ON cashbook_entries(organization_id, entry_date DESC);
CREATE INDEX IF NOT EXISTS idx_docs_org_expiry ON documents(organization_id, expiry_date);
CREATE INDEX IF NOT EXISTS idx_gps_trip_time ON gps_points(trip_id, recorded_at DESC);
