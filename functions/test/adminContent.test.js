const { test, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const Module = require("node:module");

const documents = new Map();
let nextId = 0;
let failCommit = false;

function reference(collection, id) {
  const key = `${collection}/${id}`;
  return { id, key };
}

const database = {
  collection(name) {
    return { doc: id => reference(name, id || `generated-${++nextId}`) };
  },
  async runTransaction(callback) {
    const writes = [];
    const transaction = {
      async get(ref) {
        const data = documents.get(ref.key);
        return { exists: !!data, get: field => data[field] };
      },
      create: (ref, data) => writes.push(() => documents.set(ref.key, data)),
      update: (ref, data) => writes.push(() => documents.set(ref.key, { ...documents.get(ref.key), ...data })),
      delete: ref => writes.push(() => documents.delete(ref.key)),
    };
    await callback(transaction);
    if (failCommit) throw new Error("Transaction failed");
    writes.forEach(write => write());
  },
};

const firestore = () => database;
firestore.FieldValue = { serverTimestamp: () => "server-time" };
const originalLoad = Module._load;
Module._load = function(request, parent, isMain) {
  if (request === "firebase-admin") return { firestore };
  return originalLoad.call(this, request, parent, isMain);
};
const { manageAdminContent } = require("../lib/adminContent");
Module._load = originalLoad;

const admin = { auth: { uid: "admin-uid", token: { email: "ZERO3095@hotmail.com", email_verified: true } } };
const product = { name: "Clippers", description: "", imageUrl: "", priceMinor: 1234, currency: "USD" };
const event = {
  title: "Barber event", description: "", providerName: "", imageUrl: "",
  location: "", dateLabel: "", actionUrl: "",
};
const auditEntries = () => [...documents.entries()].filter(([key]) => key.startsWith("adminContentAudit/"));

beforeEach(() => {
  documents.clear();
  nextId = 0;
  failCommit = false;
});

test("requires a verified configured administrator", async () => {
  for (const context of [
    {},
    { auth: { uid: "u", token: { email: "zero3095@hotmail.com", email_verified: false } } },
    { auth: { uid: "u", token: { email: "other@example.com", email_verified: true } } },
  ]) {
    await assert.rejects(manageAdminContent({ type: "product", operation: "create", content: product }, context),
      error => error.code === "permission-denied");
  }
  assert.equal(documents.size, 0);
});

test("rejects malformed content and operations without writes", async () => {
  for (const request of [
    { type: "product", operation: "create", content: { ...product, priceMinor: 1.5 } },
    { type: "product", operation: "create", content: { ...product, currency: "EUR" } },
    { type: "event", operation: "create", content: { ...event, actionUrl: "http://example.com" } },
    { type: "product", operation: "publish", id: "a", published: "true" },
    { type: "product", operation: "delete", id: "a/b" },
  ]) {
    await assert.rejects(manageAdminContent(request, admin), error => error.code === "invalid-argument");
  }
  assert.equal(documents.size, 0);
});

test("creates drafts and audits product lifecycle atomically", async () => {
  const { id } = await manageAdminContent({ type: "product", operation: "create", content: product }, admin);
  const key = `shopProducts/${id}`;
  assert.equal(documents.get(key).published, false);
  await manageAdminContent({ type: "product", operation: "update", id, content: { ...product, priceMinor: 55 } }, admin);
  await manageAdminContent({ type: "product", operation: "publish", id, published: true }, admin);
  assert.equal(documents.get(key).priceMinor, 55);
  assert.equal(documents.get(key).published, true);
  await manageAdminContent({ type: "product", operation: "delete", id }, admin);
  assert.equal(documents.has(key), false);
  assert.deepEqual(auditEntries().map(([, entry]) => entry.operation), ["create", "update", "publish", "delete"]);
  assert.ok(auditEntries().every(([, entry]) => entry.actorUid === "admin-uid" && entry.itemId === id));
  failCommit = true;
  await assert.rejects(manageAdminContent({ type: "product", operation: "create", content: product }, admin));
  assert.equal(auditEntries().length, 4);
  assert.equal([...documents.keys()].filter(key => key.startsWith("shopProducts/")).length, 0);
});

test("event updates preserve other fields and cannot change schools", async () => {
  const { id } = await manageAdminContent({ type: "event", operation: "create", content: event }, admin);
  const key = `academyContent/${id}`;
  documents.set(key, { ...documents.get(key), tags: ["education"], order: 4 });
  await manageAdminContent({ type: "event", operation: "update", id, content: { ...event, title: "Updated" } }, admin);
  assert.deepEqual(documents.get(key).tags, ["education"]);
  assert.equal(documents.get(key).order, 4);
  documents.set("academyContent/school", { type: "SCHOOL" });
  await assert.rejects(manageAdminContent({ type: "event", operation: "delete", id: "school" }, admin),
    error => error.code === "failed-precondition");
  assert.equal(documents.get("academyContent/school").type, "SCHOOL");
  await assert.rejects(manageAdminContent({ type: "event", operation: "delete", id: "missing" }, admin),
    error => error.code === "not-found");
  assert.equal(auditEntries().length, 2);
});
