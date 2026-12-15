-- Rafto Row-Level Security (RLS) Policies

CREATE OR REPLACE FUNCTION public.current_org_id()
RETURNS UUID LANGUAGE SQL STABLE SECURITY DEFINER AS $$
  SELECT organization_id FROM public.profiles WHERE id = auth.uid();
$$;

CREATE OR REPLACE FUNCTION public.is_owner()
RETURNS BOOLEAN LANGUAGE SQL STABLE SECURITY DEFINER AS $$
  SELECT EXISTS (
    SELECT 1 FROM public.profiles WHERE id = auth.uid() AND role = 'OWNER'
  );
$$;

CREATE OR REPLACE FUNCTION public.current_driver_id()
RETURNS UUID LANGUAGE SQL STABLE SECURITY DEFINER AS $$
  SELECT id FROM public.drivers WHERE profile_id = auth.uid() LIMIT 1;
$$;

-- Enable RLS on all tables
ALTER TABLE organizations ENABLE ROW LEVEL SECURITY;
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE vehicles ENABLE ROW LEVEL SECURITY;
ALTER TABLE drivers ENABLE ROW LEVEL SECURITY;
ALTER TABLE driver_attendance ENABLE ROW LEVEL SECURITY;
ALTER TABLE driver_salary_ledger ENABLE ROW LEVEL SECURITY;
ALTER TABLE customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE trips ENABLE ROW LEVEL SECURITY;
ALTER TABLE fuel_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE cashbook_entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE loans ENABLE ROW LEVEL SECURITY;
ALTER TABLE emi_payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE documents ENABLE ROW LEVEL SECURITY;
ALTER TABLE maintenance_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE vehicle_checklists ENABLE ROW LEVEL SECURITY;
ALTER TABLE gps_points ENABLE ROW LEVEL SECURITY;
ALTER TABLE daily_closings ENABLE ROW LEVEL SECURITY;

-- Organizations & Profiles
CREATE POLICY org_member_read ON organizations FOR SELECT USING (id = public.current_org_id());
CREATE POLICY profile_self_or_owner ON profiles FOR SELECT USING (
  id = auth.uid() OR (organization_id = public.current_org_id() AND public.is_owner())
);
CREATE POLICY profile_self_update ON profiles FOR UPDATE USING (id = auth.uid());

-- Vehicles: Owners full CRUD; Drivers read assigned vehicle
CREATE POLICY vehicles_owner_all ON vehicles FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY vehicles_driver_read ON vehicles FOR SELECT USING (
  organization_id = public.current_org_id() AND id IN (SELECT assigned_vehicle_id FROM drivers WHERE profile_id = auth.uid())
);

-- Drivers: Owners full CRUD; Drivers read own record
CREATE POLICY drivers_owner_all ON drivers FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY drivers_self_read ON drivers FOR SELECT USING (profile_id = auth.uid());

-- Attendance & Salary Ledger
CREATE POLICY attendance_owner_all ON driver_attendance FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY attendance_driver_own ON driver_attendance FOR ALL USING (driver_id = public.current_driver_id());

CREATE POLICY salary_owner_all ON driver_salary_ledger FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY salary_driver_read ON driver_salary_ledger FOR SELECT USING (driver_id = public.current_driver_id());

-- Customers
CREATE POLICY customers_owner_all ON customers FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY customers_driver_assigned ON customers FOR SELECT USING (
  organization_id = public.current_org_id() AND id IN (SELECT customer_id FROM trips WHERE driver_id = public.current_driver_id())
);

-- Trips
CREATE POLICY trips_owner_all ON trips FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY trips_driver_own ON trips FOR ALL USING (driver_id = public.current_driver_id() OR created_by = auth.uid());

-- Fuel & Cashbook
CREATE POLICY fuel_owner_all ON fuel_logs FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY fuel_driver_own ON fuel_logs FOR ALL USING (driver_id = public.current_driver_id() OR created_by = auth.uid());

CREATE POLICY cashbook_owner_all ON cashbook_entries FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY cashbook_driver_own ON cashbook_entries FOR ALL USING (driver_id = public.current_driver_id() OR created_by = auth.uid());

-- Loans & EMI (Confidential: Owner only unless driver explicitly permitted)
CREATE POLICY loans_owner_only ON loans FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY emi_owner_only ON emi_payments FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());

-- Documents, Maintenance, Checklists, GPS, Daily Closing
CREATE POLICY docs_owner_all ON documents FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY docs_driver_read ON documents FOR SELECT USING (
  organization_id = public.current_org_id() AND vehicle_id IN (SELECT assigned_vehicle_id FROM drivers WHERE profile_id = auth.uid())
);

CREATE POLICY maint_owner_all ON maintenance_logs FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY maint_driver_read_insert ON maintenance_logs FOR SELECT USING (organization_id = public.current_org_id());

CREATE POLICY checklist_owner_all ON vehicle_checklists FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY checklist_driver_own ON vehicle_checklists FOR ALL USING (driver_id = public.current_driver_id());

CREATE POLICY gps_owner_read ON gps_points FOR SELECT USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY gps_driver_insert ON gps_points FOR INSERT WITH CHECK (driver_id = public.current_driver_id());

CREATE POLICY closing_owner_all ON daily_closings FOR ALL USING (organization_id = public.current_org_id() AND public.is_owner());
CREATE POLICY closing_driver_own ON daily_closings FOR ALL USING (created_by = auth.uid());
