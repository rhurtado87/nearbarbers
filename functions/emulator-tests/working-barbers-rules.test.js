const { test, after } = require("node:test");
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { collection, doc, getDocs, onSnapshot, query, setDoc, updateDoc, where } = require("firebase/firestore");
const assert = require("node:assert/strict");

test("public barber setup and working status are owner-controlled", async () => {
  const env = await initializeTestEnvironment({ projectId: "demo-nearbarbers" });
  after(() => env.cleanup());
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await Promise.all([
      setDoc(doc(db, "users/working-barber"), { role: "BARBER" }),
      setDoc(doc(db, "users/working-other"), { role: "BARBER" }),
      setDoc(doc(db, "users/working-client"), { role: "CLIENT" }),
      setDoc(doc(db, "barbers/working-other"), { name: "Existing", isAvailable: false }),
    ]);
  });

  const barber = env.authenticatedContext("working-barber").firestore();
  const other = env.authenticatedContext("working-other").firestore();
  const client = env.authenticatedContext("working-client").firestore();
  const anonymous = env.unauthenticatedContext().firestore();
  const profile = { name: "Alex", shopCity: "Tijuana", specialties: ["Fades"], isWorkingToday: false };
  const ref = doc(barber, "barbers/working-barber");

  await assertFails(setDoc(ref, { ...profile, name: "  " }));
  await assertFails(setDoc(ref, { ...profile, isWorkingToday: true }));
  await assertFails(setDoc(ref, { ...profile, isAvailable: true }));
  await assertFails(setDoc(doc(client, "barbers/working-client"), profile));
  await assertFails(setDoc(doc(other, "barbers/working-barber"), profile));
  await assertSucceeds(setDoc(ref, profile));
  await assertSucceeds(updateDoc(ref, { name: "Alex B", shopCity: "Ensenada", specialties: ["Cuts"] }));
  await assertFails(updateDoc(ref, { name: "   " }));
  await assertFails(updateDoc(doc(client, "barbers/working-barber"), { name: "Other" }));
  await assertFails(updateDoc(doc(client, "barbers/working-barber"), { isWorkingToday: true }));
  await assertFails(updateDoc(ref, { isWorkingToday: true, isAvailable: true }));
  await assertSucceeds(updateDoc(ref, { isWorkingToday: true }));
  await assertSucceeds(updateDoc(doc(other, "barbers/working-other"), { isWorkingToday: true }));
  const working = query(collection(client, "barbers"), where("isWorkingToday", "==", true));
  assert.equal((await assertSucceeds(getDocs(working))).size, 2);
  await assertFails(getDocs(query(collection(anonymous, "barbers"), where("isWorkingToday", "==", true))));
  const updatedList = new Promise((resolve, reject) => {
    const timer = setTimeout(() => { unsubscribe(); reject(new Error("Timed out waiting for live update")); }, 10000);
    const unsubscribe = onSnapshot(working, snapshot => {
      if (!snapshot.metadata.fromCache && snapshot.size === 1) {
        clearTimeout(timer);
        unsubscribe();
        resolve(snapshot.docs[0].id);
      }
    }, error => { clearTimeout(timer); reject(error); });
  });
  await assertSucceeds(updateDoc(ref, { isWorkingToday: false }));
  assert.equal(await updatedList, "working-other");
  assert.equal((await assertSucceeds(getDocs(working))).size, 1);
});
