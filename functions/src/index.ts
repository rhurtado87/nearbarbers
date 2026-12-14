/**
 * Cloud Functions Entry Point
 * Authentication & Authorization API Endpoints
 */

const functions = require("firebase-functions");
const admin = require("firebase-admin");
const express = require("express");
const cors = require("cors");
const { manageAdminContent } = require("./adminContent");
const { messaging } = require("./messaging");
const { manageBarberVerification, manageAppointmentStatus } = require("./barberAppointments");
const { booking } = require("./booking");
const { publishFavoriteAlerts, sendFavoriteAlert } = require("./favoriteAlerts");

// Initialize Firebase Admin
admin.initializeApp();

// Initialize Express app
const app = express();

// Middleware
app.use(cors({ origin: true }));
app.use(express.json());

// ==================== AUTH ENDPOINTS ====================

/**
 * Register new user
 * POST /api/auth/register
 */
app.post("/api/auth/register", async (req, res) => {
  try {
    const request = req.body;
    res.status(201).json({
      success: true,
      message: "User registered successfully - API endpoint working",
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: { message: error.message },
    });
  }
});

/**
 * Get current user
 * GET /api/auth/me
 */
app.get("/api/auth/me", async (req, res) => {
  try {
    res.json({
      success: true,
      message: "Auth endpoint working",
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: { message: error.message },
    });
  }
});

/**
 * Create barbershop
 * POST /api/barbershops
 */
app.post("/api/barbershops", async (req, res) => {
  try {
    res.status(201).json({
      success: true,
      message: "Barbershop created successfully - API endpoint working",
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: { message: error.message },
    });
  }
});

/**
 * Get user barbershops
 * GET /api/barbershops
 */
app.get("/api/barbershops", async (req, res) => {
  try {
    res.json({
      success: true,
      barbershops: [],
      message: "Barbershop listing endpoint working",
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: { message: error.message },
    });
  }
});

/**
 * Health check
 * GET /api/health
 */
app.get("/api/health", (req, res) => {
  res.json({
    status: "ok",
    message: "NearBarbers Security API v1 is running",
    timestamp: new Date().toISOString(),
  });
});

// Export as Cloud Function
exports.api = functions.https.onRequest(app);
exports.manageAdminContent = functions.https.onCall(manageAdminContent);
exports.messaging = functions.https.onCall(messaging);
exports.manageBarberVerification = functions.https.onCall(manageBarberVerification);
exports.manageAppointmentStatus = functions.https.onCall(manageAppointmentStatus);
exports.booking = functions.https.onCall(booking);
exports.favoritePresenceChanged = functions.runWith({ failurePolicy: true })
  .firestore.document("barbers/{barberId}").onUpdate((change, context) =>
    publishFavoriteAlerts(change.before.data(), change.after.data(), context.params.barberId, context.eventId, context.timestamp));
exports.favoriteAlertCreated = functions.runWith({ failurePolicy: true })
  .firestore.document("users/{clientId}/favoriteAlerts/{alertId}").onCreate((snapshot, context) =>
    sendFavoriteAlert(context.params.alertId, context.params.clientId, snapshot.data()));
