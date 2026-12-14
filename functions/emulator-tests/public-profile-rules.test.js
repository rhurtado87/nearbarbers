const { test, after } = require("node:test");
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { doc, getDoc, setDoc, updateDoc, writeBatch } = require("firebase/firestore");
const assert = require("node:assert/strict");

test("public profile edits are owner-only and preserve unrelated barber data", async () => {
  const env = await initializeTestEnvironment({ projectId: "demo-nearbarbers" });
  after(() => env.cleanup());
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await Promise.all([
      setDoc(doc(db, "users/profile-owner"), { role: "BARBER", name: "Old" }),
      setDoc(doc(db, "users/profile-other"), { role: "BARBER" }),
      setDoc(doc(db, "users/profile-client"), { role: "CLIENT" }),
      setDoc(doc(db, "barbers/profile-owner"), {
        name: "Old", shopCity: "City", specialties: ["Fades"], isWorkingToday: false,
        isTeachingToday: false, isAvailable: true, services: ["Legacy booking service"],
        availableSlots: ["10:00"], availableDates: ["2027-01-01"], customExistingField: "preserve"
      }),
    ]);
  });
  const owner = env.authenticatedContext("profile-owner").firestore();
  const other = env.authenticatedContext("profile-other").firestore();
  const client = env.authenticatedContext("profile-client").firestore();
  const ref = doc(owner, "barbers/profile-owner");
  const details = {
    name: "Alex", bio: "Expert fades", profileImageUrl: "https://example.com/profile.jpg",
    coverImageUrl: "https://example.com/cover.jpg", portfolioImageUrls: ["https://example.com/work.jpg"],
    isAtShop: true, acceptsWalkIns: true, inclusiveCareOptions: ["CHILDREN"],
    publicServices: [{ name: "Cut", price: 25.5, durationMinutes: 30, imageUrl: null }]
  };
  await assertFails(updateDoc(doc(other, "barbers/profile-owner"), details));
  await assertFails(updateDoc(doc(client, "barbers/profile-owner"), details));
  await assertFails(updateDoc(ref, { bio: "x", isWorkingToday: true }));
  await assertFails(updateDoc(ref, { bio: "x", isAvailable: false }));
  await assertFails(updateDoc(ref, { coverImageUrl: "http://insecure.example" }));
  await assertFails(updateDoc(ref, { publicServices: "not a list" }));
  await assertFails(updateDoc(ref, { portfolioImageUrls: ["https://valid.example", 123] }));
  const batch = writeBatch(owner);
  batch.update(ref, details);
  batch.update(doc(owner, "users/profile-owner"), { name: "Alex" });
  await assertSucceeds(batch.commit());
  const result = (await assertSucceeds(getDoc(doc(client, "barbers/profile-owner")))).data();
  assert.equal(result.bio, "Expert fades");
  assert.deepEqual(result.publicServices, details.publicServices);
  assert.deepEqual(result.services, ["Legacy booking service"]);
  assert.equal(result.isAvailable, true);
  assert.equal(result.isWorkingToday, false);
  assert.equal(result.customExistingField, "preserve");
  assert.equal((await getDoc(doc(owner, "users/profile-owner"))).data().name, "Alex");
  await assertSucceeds(updateDoc(ref, {
    name: "Max Profile", bio: "Updated bio", profileImageUrl: "https://example.com/new-profile.jpg",
    coverImageUrl: "https://example.com/new-cover.jpg", isAtShop: false, acceptsWalkIns: false,
    inclusiveCareOptions: ["RECOVERY", "CHILDREN", "DISABILITY", "LIMITED_MOBILITY"],
    publicServices: Array.from({ length: 20 }, (_, i) => ({ name: `Cut ${i}`, price: i, durationMinutes: 30 })),
    portfolioImageUrls: Array.from({ length: 12 }, (_, i) => `https://example.com/${i}.jpg`)
  }));
  await assertFails(updateDoc(ref, { publicServices: Array.from({ length: 21 }, () => ({ name: "Cut", price: 1, durationMinutes: 30 })) }));
});
