const { test, after } = require("node:test");
const assert = require("node:assert/strict");
const admin = require("firebase-admin");
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { doc, getDoc, setDoc, updateDoc } = require("firebase/firestore");

admin.initializeApp({ projectId: "demo-nearbarbers" });
after(async () => admin.app().delete());
const { manageBarberVerification, manageAppointmentStatus } = require("../lib/barberAppointments");
const context = uid => ({ auth: { uid, token: {} } });
const administrator = { auth: { uid: "adminReview", token: { email: "zero3095@hotmail.com", email_verified: true } } };

test("barbers can accept appointments and publish availability without barber verification", async () => {
  const db = admin.firestore();
  const env = await initializeTestEnvironment({ projectId: "demo-nearbarbers" });
  after(async () => env.cleanup());
  const barber = "verifiedBarberTest";
  const client = "appointmentClientTest";
  const profile = {
    name: "Barber", isAvailable: false, availableSlots: ["10:00"], availableDates: ["2027-01-01"],
    availableWeekdays: [1], workStartTime: "09:00", workEndTime: "17:00",
    acceptsWalkIns: false, services: ["Cut"], specialties: [], portfolioImageUrls: [], portfolioImages: [],
    countryCode: "US",
  };
  await Promise.all([
    db.doc(`users/${barber}`).set({ role: "BARBER" }),
    db.doc("users/unverifiedMexicoBarber").set({ role: "BARBER" }),
    db.doc("barbers/unverifiedMexicoBarber").set({ ...profile, countryCode: "MX" }),
    db.doc(`users/${client}`).set({ role: "CLIENT" }),
    db.doc(`barbers/${barber}`).set(profile),
    db.doc("appointments/requestTest").set({
      barberId: barber, userId: client, clientName: "Client", serviceName: "Cut",
      startsAt: admin.firestore.Timestamp.fromMillis(2000000000000), status: "PENDING",
    }),
    db.doc("appointments/declineTest").set({
      barberId: barber, userId: client, clientName: "Client", serviceName: "Cut",
      startsAt: admin.firestore.Timestamp.fromMillis(2000000000000), status: "PENDING",
    }),
  ]);
  const barberDb = env.authenticatedContext(barber).firestore();
  const otherDb = env.authenticatedContext("stranger").firestore();
  const adminDb = env.authenticatedContext("adminReview", { email: "zero3095@hotmail.com", email_verified: true }).firestore();
  await assertSucceeds(updateDoc(doc(barberDb, `barbers/${barber}`), { isAvailable: true }));
  const mexicoDb = env.authenticatedContext("unverifiedMexicoBarber").firestore();
  await assertSucceeds(updateDoc(doc(mexicoDb, "barbers/unverifiedMexicoBarber"), { isAvailable: true }));
  await assert.rejects(manageAppointmentStatus({ id: "requestTest", decision: "APPROVED" }, context("stranger")),
    error => error.code === "permission-denied");
  await manageAppointmentStatus({ id: "requestTest", decision: "APPROVED" }, context(barber));
  assert.equal((await db.doc("appointments/requestTest").get()).get("status"), "APPROVED");
  await manageAppointmentStatus({ id: "declineTest", decision: "DECLINED" }, context(barber));
  assert.equal((await db.doc("appointments/declineTest").get()).get("status"), "DECLINED");
  await assertFails(updateDoc(doc(barberDb, "appointments/requestTest"), { status: "APPROVED" }));
  await assertFails(setDoc(doc(barberDb, `barberVerifications/${barber}`), { status: "APPROVED" }));
  await assert.rejects(manageBarberVerification({ operation: "submit", licenseNumber: "x",
    credentialType: "CA_BARBER_LICENSE", hasInsurance: false }, context(client)),
    error => error.code === "permission-denied");

  await manageBarberVerification({ operation: "submit", licenseNumber: "LIC-TEST",
    credentialType: "CA_BARBER_LICENSE", hasInsurance: false }, context(barber));
  const submitted = await db.doc(`barberVerifications/${barber}`).get();
  await assertSucceeds(getDoc(doc(barberDb, `barberVerifications/${barber}`)));
  await assertSucceeds(getDoc(doc(adminDb, `barberVerifications/${barber}`)));
  await assertFails(getDoc(doc(otherDb, `barberVerifications/${barber}`)));
  const review = { operation: "review", barberId: barber, submissionId: submitted.get("submissionId"), decision: "APPROVED" };
  await assert.rejects(manageBarberVerification(review, context(barber)), error => error.code === "permission-denied");
  await manageBarberVerification(review, administrator);
  await assertSucceeds(updateDoc(doc(barberDb, `barbers/${barber}`), { isAvailable: true }));
  await assert.rejects(manageAppointmentStatus({ id: "requestTest", decision: "DECLINED" }, context(barber)),
    error => error.code === "failed-precondition");

  await manageBarberVerification({ operation: "submit", licenseNumber: "NEW-LIC",
    credentialType: "NY_BARBER_LICENSE", hasInsurance: true }, context(barber));
  assert.equal((await db.doc(`barbers/${barber}`).get()).get("isAvailable"), true);
  await assert.rejects(manageBarberVerification(review, administrator), error => error.code === "failed-precondition");
  await assertSucceeds(updateDoc(doc(barberDb, `barbers/${barber}`), { isAvailable: true }));
  const secondId = (await db.doc(`barberVerifications/${barber}`).get()).get("submissionId");
  await manageBarberVerification({ ...review, submissionId: secondId }, administrator);
  await assertSucceeds(updateDoc(doc(barberDb, `barbers/${barber}`), { isAvailable: true }));
  await manageBarberVerification({ ...review, submissionId: secondId, decision: "REVOKED" }, administrator);
  assert.equal((await db.doc(`barbers/${barber}`).get()).get("isAvailable"), true);
  assert.equal((await db.doc("appointments/requestTest").get()).get("status"), "APPROVED");
  await assertSucceeds(updateDoc(doc(barberDb, `barbers/${barber}`), { isAvailable: true }));
  assert.equal((await db.collection("barberVerificationAudit").where("barberId", "==", barber).get()).size, 5);
  assert.equal((await db.collection("appointmentAudit").where("appointmentId", "==", "requestTest").get()).size, 1);
});

test("credential choice is required, validated, and stored for manual review", async () => {
  const db = admin.firestore();
  const barber = "credentialChoiceTest";
  await db.doc(`users/${barber}`).set({ role: "BARBER" });
  const submission = { operation: "submit", licenseNumber: "TEST-123", hasInsurance: false };
  await assert.rejects(manageBarberVerification(submission, context(barber)),
    error => error.code === "invalid-argument");
  await assert.rejects(manageBarberVerification({ ...submission, credentialType: "OTHER" }, context(barber)),
    error => error.code === "invalid-argument");
  for (const credentialType of ["CA_BARBER_LICENSE", "NY_BARBER_LICENSE", "MX_CONOCER_CERTIFICATE"]) {
    await manageBarberVerification({ ...submission, credentialType }, context(barber));
    const saved = await db.doc(`barberVerifications/${barber}`).get();
    assert.equal(saved.get("credentialType"), credentialType);
    assert.equal(saved.get("status"), "PENDING");
  }
});
