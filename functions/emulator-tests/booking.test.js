const { test, after } = require("node:test");
const assert = require("node:assert/strict");
const admin = require("firebase-admin");
const { initializeTestEnvironment, assertFails } = require("@firebase/rules-unit-testing");
const { doc, setDoc } = require("firebase/firestore");
admin.initializeApp({ projectId: "demo-nearbarbers" });
after(() => admin.app().delete());
const { booking, validStart } = require("../lib/booking");
const { manageAppointmentStatus } = require("../lib/barberAppointments");
const context = uid => ({ auth: { uid, token: {} } });

test("requests are authorized, hold overlapping times, and release on decline or cancellation", async () => {
  const db = admin.firestore();
  const barber = "bookingBarber";
  const client = "bookingClient";
  const other = "bookingOther";
  const service = { name: "Cut", price: 25, durationMinutes: 60 };
  await Promise.all([
    db.doc(`users/${barber}`).set({ role: "BARBER" }),
    db.doc(`users/${client}`).set({ role: "CLIENT", name: "Client" }),
    db.doc(`users/${other}`).set({ role: "CLIENT", name: "Other" }),
    db.doc(`barbers/${barber}`).set({ name: "Barber", publicServices: [service] }),
  ]);
  const schedule = { days: [1, 2, 3, 4, 5, 6, 7], start: "00:00", end: "23:59", timeZone: "UTC" };
  await booking({ operation: "saveSchedule", schedule }, context(barber));
  const env = await initializeTestEnvironment({ projectId: "demo-nearbarbers" });
  after(() => env.cleanup());
  const clientDb = env.authenticatedContext(client).firestore();
  await assertFails(setDoc(doc(clientDb, `bookingLocks/${barber}`), { reservations: [] }));
  await assertFails(setDoc(doc(clientDb, `bookingSchedules/${barber}`), schedule));
  await assertFails(setDoc(doc(clientDb, "appointments/forged"), { userId: client, barberId: barber }));
  await assert.rejects(booking({ operation: "saveSchedule", schedule }, context(client)), e => e.code === "permission-denied");
  const date = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  const options = await booking({ operation: "getSlots", barberId: barber, date, durationMinutes: 60 }, context(client));
  const start = options.slots[0];
  const request = { operation: "request", barberId: barber, serviceIndex: 0, service, startsAt: start };
  await assert.rejects(booking({ ...request, service: { ...service, price: 1 } }, context(client)), e => e.code === "failed-precondition");
  const results = await Promise.allSettled([booking(request, context(client)), booking(request, context(other))]);
  assert.equal(results.filter(result => result.status === "fulfilled").length, 1);
  const appointment = results.find(result => result.status === "fulfilled").value.id;
  const owner = (await db.doc(`appointments/${appointment}`).get()).get("userId");
  await assert.rejects(booking({ ...request, startsAt: start + 30 * 60000 }, context(client)), e => e.code === "failed-precondition");
  const remaining = await booking({ operation: "getSlots", barberId: barber, date, durationMinutes: 60 }, context(client));
  assert(!remaining.slots.includes(start));
  assert(!remaining.slots.includes(start + 30 * 60000));
  await assert.rejects(booking({ operation: "cancel", id: appointment }, context(owner === client ? other : client)), e => e.code === "permission-denied");
  await manageAppointmentStatus({ id: appointment, decision: "DECLINED" }, context(barber));
  assert((await booking({ operation: "getSlots", barberId: barber, date, durationMinutes: 60 }, context(client))).slots.includes(start));
  const second = await booking(request, context(client));
  await manageAppointmentStatus({ id: second.id, decision: "APPROVED" }, context(barber));
  await booking({ operation: "cancel", id: second.id }, context(client));
  assert.equal((await db.doc(`appointments/${second.id}`).get()).get("status"), "CANCELLED");
  assert((await booking({ operation: "getSlots", barberId: barber, date, durationMinutes: 60 }, context(client))).slots.includes(start));
  const outsideHorizon = new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 10);
  await assert.rejects(booking({ operation: "getSlots", barberId: barber, date: outsideHorizon, durationMinutes: 60 }, context(client)), e => e.code === "invalid-argument");
  await db.doc("appointments/legacyBookingTest").set({
    userId: client, barberId: barber, startsAt: admin.firestore.Timestamp.fromMillis(start), status: "APPROVED",
  });
  await assert.rejects(booking(request, context(client)), e => e.code === "failed-precondition");
  await db.doc("appointments/legacyBookingTest").update({ durationMinutes: 60 });
  await assert.rejects(booking(request, context(client)), e => e.code === "failed-precondition");
});

test("working hours are checked across daylight-saving changes", () => {
  const schedule = { days: [7], start: "01:00", end: "03:00", timeZone: "America/New_York" };
  const now = Date.parse("2026-03-01T00:00:00Z");
  assert.equal(validStart(Date.parse("2026-03-08T06:30:00Z"), 30, schedule, now), true);
  assert.equal(validStart(Date.parse("2026-03-08T06:30:00Z"), 60, schedule, now), false);
  const fallNow = Date.parse("2026-10-25T00:00:00Z");
  assert.equal(validStart(Date.parse("2026-11-01T05:30:00Z"), 60, schedule, fallNow), true);
  assert.equal(validStart(Date.parse("2026-11-01T06:30:00Z"), 60, schedule, fallNow), true);
});
