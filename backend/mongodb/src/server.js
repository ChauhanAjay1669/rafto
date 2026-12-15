import "dotenv/config";
import express from "express";
import cors from "cors";
import mongoose from "mongoose";
import bcrypt from "bcryptjs";
import jwt from "jsonwebtoken";
import {
  UserModel, VehicleModel, DriverModel, CustomerModel, TripModel,
  FuelLogModel, CashbookModel, LoanModel, DocumentModel, MaintenanceModel, GpsPointModel
} from "./models/Schemas.js";
import { requireAuth, requireOwner } from "./middleware/auth.js";

const app = express();
app.use(cors());
app.use(express.json({ limit: "10mb" }));

const JWT_SECRET = process.env.JWT_SECRET || "dev-secret";

app.get("/health", (_req, res) => res.json({ ok: true, db: mongoose.connection.readyState === 1 ? "connected" : "disconnected" }));

// Auth: Register & Login
app.post("/api/auth/register", async (req, res) => {
  try {
    const { fullName, emailOrPhone, password, role = "OWNER", organizationId } = req.body;
    const passwordHash = await bcrypt.hash(password, 10);
    const orgId = organizationId || `org-${Date.now()}`;
    const user = await UserModel.create({ fullName, emailOrPhone, passwordHash, role, organizationId: orgId });
    const token = jwt.sign({ id: user._id, organizationId: orgId, role: user.role }, JWT_SECRET, { expiresIn: "30d" });
    res.status(201).json({ token, user: { id: user._id, fullName, role: user.role, organizationId: orgId } });
  } catch (err) {
    res.status(400).json({ error: err.message });
  }
});

app.post("/api/auth/login", async (req, res) => {
  const { emailOrPhone, password } = req.body;
  const user = await UserModel.findOne({ emailOrPhone });
  if (!user || !(await bcrypt.compare(password, user.passwordHash))) {
    return res.status(401).json({ error: "Invalid credentials" });
  }
  const token = jwt.sign({ id: user._id, organizationId: user.organizationId, role: user.role }, JWT_SECRET, { expiresIn: "30d" });
  res.json({ token, user: { id: user._id, fullName: user.fullName, role: user.role, organizationId: user.organizationId } });
});

// Idempotent Offline-First Sync Endpoint
const syncModels = {
  vehicles: VehicleModel,
  drivers: DriverModel,
  customers: CustomerModel,
  trips: TripModel,
  fuelLogs: FuelLogModel,
  cashbook: CashbookModel,
  loans: LoanModel,
  documents: DocumentModel,
  maintenance: MaintenanceModel
};

app.post("/api/sync/push", requireAuth, async (req, res) => {
  const { entity, items = [] } = req.body;
  const Model = syncModels[entity];
  if (!Model) return res.status(400).json({ error: "Unknown entity" });
  if (entity === "loans" && req.user.role !== "OWNER") return res.status(403).json({ error: "Owner only" });

  const results = [];
  for (const item of items) {
    const doc = await Model.findOneAndUpdate(
      { clientId: item.id || item.clientId, organizationId: req.user.organizationId },
      { ...item, clientId: item.id || item.clientId, organizationId: req.user.organizationId, createdBy: req.user.id },
      { upsert: true, new: true }
    );
    results.push(doc.clientId);
  }
  res.json({ synced: results.length, ids: results });
});

app.get("/api/sync/pull", requireAuth, async (req, res) => {
  const org = { organizationId: req.user.organizationId, isDeleted: false };
  const isOwner = req.user.role === "OWNER";
  const [vehicles, drivers, customers, trips, fuelLogs, cashbook, loans, documents, maintenance] = await Promise.all([
    VehicleModel.find(org),
    DriverModel.find(org),
    CustomerModel.find(org),
    TripModel.find(org),
    FuelLogModel.find(org),
    isOwner ? CashbookModel.find(org) : CashbookModel.find({ ...org, createdBy: req.user.id }),
    isOwner ? LoanModel.find(org) : Promise.resolve([]),
    DocumentModel.find(org),
    MaintenanceModel.find(org)
  ]);
  res.json({ vehicles, drivers, customers, trips, fuelLogs, cashbook, loans, documents, maintenance });
});

// Live GPS Tracking Endpoints
app.post("/api/gps", requireAuth, async (req, res) => {
  const pt = await GpsPointModel.create({ ...req.body, organizationId: req.user.organizationId, driverId: req.user.id });
  res.status(201).json(pt);
});

app.get("/api/gps/:tripId", requireAuth, requireOwner, async (req, res) => {
  const pts = await GpsPointModel.find({ organizationId: req.user.organizationId, tripId: req.params.tripId }).sort({ recordedAt: 1 });
  res.json(pts);
});

const port = process.env.PORT || 4000;
const mongoUri = process.env.MONGODB_URI;
if (!mongoUri || mongoUri.includes("<username>")) {
  console.error("Missing online MONGODB_URI (MongoDB Atlas mongodb+srv://...) in backend/mongodb/.env");
  process.exit(1);
}

mongoose.connect(mongoUri).then(() => {
  console.log("Connected to Online MongoDB Atlas");
  app.listen(port, () => console.log(`Rafto MongoDB API listening on :${port}`));
}).catch((err) => {
  console.error("MongoDB connection error:", err.message);
  process.exit(1);
});
