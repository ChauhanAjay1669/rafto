import mongoose from "mongoose";

const baseFields = {
  clientId: { type: String, required: true, index: true },
  organizationId: { type: String, required: true, index: true },
  createdBy: { type: String },
  idempotencyKey: { type: String, unique: true, sparse: true },
  clientUpdatedAt: { type: Number, default: 0 },
  isDeleted: { type: Boolean, default: false }
};

export const UserModel = mongoose.model("User", new mongoose.Schema({
  organizationId: { type: String, required: true, index: true },
  role: { type: String, enum: ["OWNER", "DRIVER"], required: true },
  fullName: { type: String, required: true },
  emailOrPhone: { type: String, required: true, unique: true },
  passwordHash: { type: String, required: true },
  preferredLanguage: { type: String, enum: ["en", "hi"], default: "en" },
  permissions: { type: Object, default: {} }
}, { timestamps: true }));

export const VehicleModel = mongoose.model("Vehicle", new mongoose.Schema({
  ...baseFields,
  registrationNumber: { type: String, required: true },
  brand: String,
  model: String,
  category: String,
  engineNumber: String,
  chassisNumber: String,
  purchasePrice: Number,
  monthlyEmi: Number,
  currentOdometer: { type: Number, default: 0 }
}, { timestamps: true }));

export const DriverModel = mongoose.model("Driver", new mongoose.Schema({
  ...baseFields,
  name: { type: String, required: true },
  mobile: { type: String, required: true },
  licenceNumber: String,
  licenceExpiry: String,
  assignedVehicleId: String,
  monthlySalary: { type: Number, default: 0 },
  advanceBalance: { type: Number, default: 0 },
  permissions: { type: Object, default: {} }
}, { timestamps: true }));

export const CustomerModel = mongoose.model("Customer", new mongoose.Schema({
  ...baseFields,
  name: { type: String, required: true },
  mobile: { type: String, required: true },
  businessName: String,
  address: String,
  paymentDueDate: String
}, { timestamps: true }));

export const TripModel = mongoose.model("Trip", new mongoose.Schema({
  ...baseFields,
  vehicleId: String,
  driverId: String,
  customerId: String,
  tripCode: String,
  tripDate: String,
  pickupLocation: String,
  destination: String,
  customerName: String,
  customerContact: String,
  goodsType: String,
  goodsWeightKg: Number,
  freightAmount: Number,
  advancePayment: Number,
  remainingPayment: Number,
  startOdometer: Number,
  endOdometer: Number,
  totalKm: Number,
  status: { type: String, enum: ["PLANNED", "STARTED", "IN_PROGRESS", "COMPLETED", "CANCELLED"], default: "PLANNED" },
  notes: String
}, { timestamps: true }));

export const FuelLogModel = mongoose.model("FuelLog", new mongoose.Schema({
  ...baseFields,
  vehicleId: String,
  driverId: String,
  tripId: String,
  fuelDate: String,
  pumpName: String,
  litres: Number,
  pricePerLitre: Number,
  totalAmount: Number,
  odometerReading: Number,
  isFullTank: { type: Boolean, default: true },
  paymentMethod: String
}, { timestamps: true }));

export const CashbookModel = mongoose.model("CashbookEntry", new mongoose.Schema({
  ...baseFields,
  vehicleId: String,
  driverId: String,
  tripId: String,
  customerId: String,
  entryDate: String,
  entryType: { type: String, enum: ["INCOME", "EXPENSE"] },
  category: String,
  amount: Number,
  paymentMethod: String,
  notes: String
}, { timestamps: true }));

export const LoanModel = mongoose.model("Loan", new mongoose.Schema({
  ...baseFields,
  vehicleId: String,
  financeCompany: String,
  originalAmount: Number,
  interestRate: Number,
  rateType: String,
  tenureMonths: Number,
  emiAmount: Number,
  emiDueDay: Number,
  totalInstalments: Number,
  paidInstalments: Number,
  lenderConfirmedBalance: Number
}, { timestamps: true }));

export const DocumentModel = mongoose.model("Document", new mongoose.Schema({
  ...baseFields,
  vehicleId: String,
  docType: String,
  title: String,
  docNumber: String,
  expiryDate: String,
  fileUri: String
}, { timestamps: true }));

export const MaintenanceModel = mongoose.model("Maintenance", new mongoose.Schema({
  ...baseFields,
  vehicleId: String,
  serviceDate: String,
  serviceType: String,
  odometerAtService: Number,
  cost: Number,
  serviceCentreName: String,
  nextServiceOdometer: Number
}, { timestamps: true }));

export const GpsPointModel = mongoose.model("GpsPoint", new mongoose.Schema({
  organizationId: { type: String, required: true, index: true },
  tripId: { type: String, required: true, index: true },
  vehicleId: String,
  driverId: String,
  latitude: Number,
  longitude: Number,
  speedMps: Number,
  recordedAt: { type: Date, default: Date.now }
}));
