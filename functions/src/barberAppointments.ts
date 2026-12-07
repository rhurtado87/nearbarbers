import * as admin from "firebase-admin";
import * as functions from "firebase-functions";

function requestObject(input: unknown): Record<string, unknown> {
  if (!input || typeof input !== "object" || Array.isArray(input)) {
    throw new functions.https.HttpsError("invalid-argument", "Invalid request.");
  }
  return input as Record<string, unknown>;
}

function signedIn(context: functions.https.CallableContext): string {
  if (!context.auth) throw new functions.https.HttpsError("unauthenticated", "Sign in first.");
  return context.auth.uid;
}

function requireAdmin(context: functions.https.CallableContext): string {
  const uid = signedIn(context);
  const token = context.auth!.token;
  if (token.email_verified !== true || typeof token.email !== "string" ||
      token.email.toLowerCase() !== "zero3095@hotmail.com") {
    throw new functions.https.HttpsError("permission-denied", "Verified administrator access is required.");
  }
  return uid;
}

function documentId(value: unknown): string {
  if (typeof value !== "string" || !value || value.length > 200 || value.includes("/") || value === "." || value === "..") {
    throw new functions.https.HttpsError("invalid-argument", "Invalid ID.");
  }
  return value;
}

export async function manageBarberVerification(input: unknown, context: functions.https.CallableContext): Promise<void> {
  const request = requestObject(input);
  const db = admin.firestore();
  if (request.operation === "submit") {
    const uid = signedIn(context);
    if (typeof request.licenseNumber !== "string" || !request.licenseNumber.trim() ||
        request.licenseNumber.length > 100 || typeof request.hasInsurance !== "boolean") {
      throw new functions.https.HttpsError("invalid-argument", "A credential number and insurance declaration are required.");
    }
    if (request.credentialType !== "CA_BARBER_LICENSE" &&
        request.credentialType !== "NY_BARBER_LICENSE" &&
        request.credentialType !== "MX_CONOCER_CERTIFICATE") {
      throw new functions.https.HttpsError("invalid-argument", "Select a supported credential.");
    }
    const verification = db.collection("barberVerifications").doc(uid);
    const barber = db.collection("barbers").doc(uid);
    const audit = db.collection("barberVerificationAudit").doc();
    const submissionId = db.collection("barberVerifications").doc().id;
    await db.runTransaction(async tx => {
      const [user, profile] = await Promise.all([
        tx.get(db.collection("users").doc(uid)), tx.get(barber),
      ]);
      if (user.get("role") !== "BARBER") {
        throw new functions.https.HttpsError("permission-denied", "A barber account is required.");
      }
      tx.set(verification, {
        licenseNumber: (request.licenseNumber as string).trim(),
        credentialType: request.credentialType,
        hasInsurance: request.hasInsurance,
        status: "PENDING", submissionId,
        submittedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
      if (profile.exists) tx.update(barber, { isAvailable: false });
      tx.create(audit, {
        actorUid: uid, barberId: uid, operation: "SUBMIT", submissionId,
        timestamp: admin.firestore.FieldValue.serverTimestamp(),
      });
    });
    return;
  }
  if (request.operation !== "review") {
    throw new functions.https.HttpsError("invalid-argument", "Invalid operation.");
  }
  const actor = requireAdmin(context);
  const barberId = documentId(request.barberId);
  const submissionId = documentId(request.submissionId);
  if (request.decision !== "APPROVED" && request.decision !== "REJECTED" && request.decision !== "REVOKED") {
    throw new functions.https.HttpsError("invalid-argument", "Invalid decision.");
  }
  const verification = db.collection("barberVerifications").doc(barberId);
  const barber = db.collection("barbers").doc(barberId);
  const audit = db.collection("barberVerificationAudit").doc();
  await db.runTransaction(async tx => {
    const [existing, user, profile] = await Promise.all([
      tx.get(verification), tx.get(db.collection("users").doc(barberId)), tx.get(barber),
    ]);
    if (user.get("role") !== "BARBER" || !existing.exists || existing.get("submissionId") !== submissionId) {
      throw new functions.https.HttpsError("failed-precondition", "Verification request is no longer current.");
    }
    const status = existing.get("status");
    if (request.decision === "REVOKED" ? status !== "APPROVED" : status !== "PENDING") {
      throw new functions.https.HttpsError("failed-precondition", "Verification status has changed.");
    }
    tx.update(verification, {
      status: request.decision, reviewedBy: actor,
      reviewedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    if (request.decision !== "APPROVED" && profile.exists) tx.update(barber, { isAvailable: false });
    tx.create(audit, {
      actorUid: actor, barberId, operation: request.decision, submissionId,
      timestamp: admin.firestore.FieldValue.serverTimestamp(),
    });
  });
}

export async function manageAppointmentStatus(input: unknown, context: functions.https.CallableContext): Promise<void> {
  const uid = signedIn(context);
  const request = requestObject(input);
  const id = documentId(request.id);
  if (request.decision !== "APPROVED" && request.decision !== "DECLINED") {
    throw new functions.https.HttpsError("invalid-argument", "Invalid decision.");
  }
  const db = admin.firestore();
  const appointment = db.collection("appointments").doc(id);
  const audit = db.collection("appointmentAudit").doc();
  await db.runTransaction(async tx => {
    const [user, verification, existing] = await Promise.all([
      tx.get(db.collection("users").doc(uid)),
      tx.get(db.collection("barberVerifications").doc(uid)),
      tx.get(appointment),
    ]);
    if (user.get("role") !== "BARBER" || !existing.exists || existing.get("barberId") !== uid) {
      throw new functions.https.HttpsError("permission-denied", "Appointment access denied.");
    }
    const clientId = existing.get("userId");
    const clientName = existing.get("clientName");
    const serviceName = existing.get("serviceName");
    if (typeof clientId !== "string" || !clientId || clientId.length > 200 ||
        clientId.includes("/") || clientId === "." || clientId === ".." ||
        typeof clientName !== "string" || !clientName.trim() || clientName.length > 150 ||
        typeof serviceName !== "string" || !serviceName.trim() || serviceName.length > 150 ||
        !(existing.get("startsAt") instanceof admin.firestore.Timestamp)) {
      throw new functions.https.HttpsError("failed-precondition", "Appointment data is invalid.");
    }
    const client = await tx.get(db.collection("users").doc(clientId));
    if (client.get("role") !== "CLIENT") {
      throw new functions.https.HttpsError("failed-precondition", "The client account is unavailable.");
    }
    if (request.decision === "APPROVED" && verification.get("status") !== "APPROVED") {
      throw new functions.https.HttpsError("permission-denied", "Administrator verification is required to approve appointments.");
    }
    if (existing.get("status") !== "PENDING") {
      throw new functions.https.HttpsError("failed-precondition", "This appointment has already been reviewed.");
    }
    tx.update(appointment, { status: request.decision, statusUpdatedAtMillis: Date.now() });
    tx.create(audit, {
      actorUid: uid, appointmentId: id, operation: request.decision,
      timestamp: admin.firestore.FieldValue.serverTimestamp(),
    });
  });
}
