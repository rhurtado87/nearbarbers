const { test, after } = require("node:test");
const assert = require("node:assert/strict");
const admin = require("firebase-admin");
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { collection, deleteDoc, doc, getDoc, getDocs, query, setDoc, updateDoc, where } = require("firebase/firestore");

admin.initializeApp({ projectId: "demo-nearbarbers" });
after(() => admin.app().delete());
const { publishFavoriteAlerts, sendFavoriteAlert } = require("../lib/favoriteAlerts");

test("favorite ownership, teacher approval, presence and private notifications", async () => {
  const env = await initializeTestEnvironment({ projectId: "demo-nearbarbers" });
  after(() => env.cleanup());
  const db = admin.firestore();
  await Promise.all([
    db.doc("users/fav-client").set({ role: "CLIENT" }),
    db.doc("users/fav-other").set({ role: "CLIENT" }),
    db.doc("users/fav-provider").set({ role: "BARBER" }),
    db.doc("barbers/fav-provider").set({ name: "Sam", isWorkingToday: false, isTeachingToday: false }),
  ]);
  const client = env.authenticatedContext("fav-client").firestore();
  const other = env.authenticatedContext("fav-other").firestore();
  const provider = env.authenticatedContext("fav-provider").firestore();
  const barberFavorite = { clientId: "fav-client", providerId: "fav-provider", kind: "BARBER", alertsEnabled: true };
  const teacherFavorite = { ...barberFavorite, kind: "TEACHER" };
  const barberRef = doc(client, "favorites/fav-client_BARBER_fav-provider");
  const teacherRef = doc(client, "favorites/fav-client_TEACHER_fav-provider");
  await assertFails(setDoc(teacherRef, teacherFavorite));
  await assertFails(updateDoc(doc(provider, "barbers/fav-provider"), { isTeachingToday: true }));
  await db.doc("teacherVerifications/fav-provider").set({ status: "APPROVED" });
  await assertSucceeds(setDoc(barberRef, barberFavorite));
  await assertSucceeds(setDoc(teacherRef, teacherFavorite));
  await assertFails(setDoc(doc(other, "favorites/fav-client_BARBER_fav-provider"), barberFavorite));
  await assertFails(getDoc(doc(other, "favorites/fav-client_BARBER_fav-provider")));
  await assertFails(updateDoc(barberRef, { providerId: "someone-else" }));
  await assertSucceeds(updateDoc(teacherRef, { alertsEnabled: false }));
  assert.equal((await assertSucceeds(getDocs(query(collection(client, "favorites"), where("clientId", "==", "fav-client"))))).size, 2);

  await assertSucceeds(updateDoc(doc(provider, "barbers/fav-provider"), { isWorkingToday: true }));
  await assertSucceeds(updateDoc(doc(provider, "barbers/fav-provider"), { isTeachingToday: true }));
  await assertFails(updateDoc(doc(client, "barbers/fav-provider"), { isWorkingToday: false }));
  const deviceId = "a".repeat(64);
  await assertSucceeds(setDoc(doc(client, `users/fav-client/notificationDevices/${deviceId}`), { token: "test-token" }));
  await assertFails(setDoc(doc(other, `users/fav-client/notificationDevices/${deviceId}`), { token: "test-token" }));
  await assertFails(setDoc(doc(client, "users/fav-client/notificationDevices/bad-id"), { token: "test-token" }));
  await assertFails(setDoc(doc(client, "users/fav-client/favoriteAlerts/fake"), { providerName: "Fake" }));

  const before = { name: "Sam", isWorkingToday: false, isTeachingToday: false };
  const afterStatus = { name: "Sam", isWorkingToday: true, isTeachingToday: true };
  const now = new Date().toISOString();
  await publishFavoriteAlerts(before, afterStatus, "fav-provider", "same-event", now);
  await publishFavoriteAlerts(before, afterStatus, "fav-provider", "same-event", now);
  let alerts = await db.collection("users/fav-client/favoriteAlerts").get();
  assert.equal(alerts.size, 1);
  assert.equal(alerts.docs[0].get("kind"), "BARBER");
  const alert = alerts.docs[0];
  const messaging = admin.messaging();
  const originalSend = messaging.sendEachForMulticast;
  const invalidRef = db.doc(`users/fav-client/notificationDevices/${"b".repeat(64)}`);
  await invalidRef.set({ token: "invalid-token" });
  let sends = 0;
  try {
    messaging.sendEachForMulticast = async message => {
      sends++;
      return { responses: message.tokens.map(token => token === "invalid-token"
        ? { success: false, error: { code: "messaging/registration-token-not-registered" } }
        : { success: true }) };
    };
    await sendFavoriteAlert(alert.id, "fav-client", alert.data());
    assert.equal(sends, 1);
    assert.equal((await invalidRef.get()).exists, false);
    await assertSucceeds(updateDoc(barberRef, { alertsEnabled: false }));
    await sendFavoriteAlert(alert.id, "fav-client", alert.data());
    assert.equal(sends, 1);
    await assertSucceeds(updateDoc(barberRef, { alertsEnabled: true }));
    messaging.sendEachForMulticast = async () => ({ responses: [{ success: false, error: { code: "messaging/internal-error" } }] });
    await assert.rejects(sendFavoriteAlert(alert.id, "fav-client", alert.data()), /delivery failed/);
    await sendFavoriteAlert(alert.id, "fav-client", { ...alert.data(), createdAt: admin.firestore.Timestamp.fromMillis(Date.now() - 86400001) });
  } finally {
    messaging.sendEachForMulticast = originalSend;
  }
  await assertSucceeds(getDoc(doc(client, `users/fav-client/favoriteAlerts/${alerts.docs[0].id}`)));
  await assertFails(getDoc(doc(other, `users/fav-client/favoriteAlerts/${alerts.docs[0].id}`)));
  await assertSucceeds(updateDoc(teacherRef, { alertsEnabled: true }));
  await publishFavoriteAlerts({ ...before, isWorkingToday: true }, afterStatus, "fav-provider", "teacher-event", now);
  await publishFavoriteAlerts(afterStatus, afterStatus, "fav-provider", "unchanged-event", now);
  alerts = await db.collection("users/fav-client/favoriteAlerts").get();
  assert.equal(alerts.size, 2);
  assert.deepEqual(new Set(alerts.docs.map(item => item.get("kind"))), new Set(["BARBER", "TEACHER"]));
  await db.doc("teacherVerifications/fav-provider").set({ status: "REVOKED" });
  await publishFavoriteAlerts(before, { ...before, isTeachingToday: true }, "fav-provider", "revoked-event", now);
  assert.equal((await db.collection("users/fav-client/favoriteAlerts").get()).size, 2);
  await db.doc("barbers/fav-provider").update({ isWorkingToday: false });
  await publishFavoriteAlerts(before, { ...before, isWorkingToday: true }, "fav-provider", "already-off-event", now);
  await publishFavoriteAlerts(before, afterStatus, "fav-provider", "old-event", new Date(Date.now() - 86400001).toISOString());
  assert.equal((await db.collection("users/fav-client/favoriteAlerts").get()).size, 2);
  await assertSucceeds(updateDoc(doc(provider, "barbers/fav-provider"), { isTeachingToday: false }));
  await assertSucceeds(deleteDoc(barberRef));
});
