const { test, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const Module = require("node:module");
const documents = new Map();
let sequence = 0;
const ref = key => ({
  id: key.split("/").pop(), key,
  collection: name => ({ doc: id => ref(`${key}/${name}/${id || `m${++sequence}`}`) }),
});
const db = {
  collection: name => ({ doc: id => ref(`${name}/${id}`) }),
  async runTransaction(work) {
    const writes = [];
    await work({
      get: async r => ({ exists: documents.has(r.key), get: key => documents.get(r.key)?.[key] }),
      create: (r, data) => writes.push(() => documents.set(r.key, data)),
      update: (r, data) => writes.push(() => documents.set(r.key, { ...documents.get(r.key), ...data })),
    });
    writes.forEach(write => write());
  },
};
const firestore = () => db;
firestore.FieldValue = { serverTimestamp: () => "now" };
const load = Module._load;
Module._load = function(request, parent, isMain) {
  if (request === "firebase-admin") return { firestore };
  return load.call(this, request, parent, isMain);
};
const { messaging } = require("../lib/messaging");
Module._load = load;
const context = uid => ({ auth: { uid, token: {} } });

beforeEach(() => {
  documents.clear();
  sequence = 0;
  documents.set("users/client", { role: "CLIENT", fullName: "Client" });
  documents.set("users/barber", { role: "BARBER" });
  documents.set("barbers/barber", { name: "Barber" });
});

test("only a client can start with an existing barber profile", async () => {
  await assert.rejects(messaging({ operation: "start", barberId: "barber" }, {}), e => e.code === "unauthenticated");
  await assert.rejects(messaging({ operation: "start", barberId: "missing" }, context("client")), e => e.code === "permission-denied");
  await assert.rejects(messaging({ operation: "start", barberId: "client" }, context("barber")), e => e.code === "permission-denied");
  const first = await messaging({ operation: "start", barberId: "barber" }, context("client"));
  const second = await messaging({ operation: "start", barberId: "barber" }, context("client"));
  assert.equal(first.id, second.id);
  assert.deepEqual(documents.get(`directChats/${first.id}`).participants, ["client", "barber"]);
});

test("messages are participant-only and unread clearing does not erase newer messages", async () => {
  const { id } = await messaging({ operation: "start", barberId: "barber" }, context("client"));
  const key = `directChats/${id}`;
  await assert.rejects(messaging({ operation: "send", id, text: "hi" }, context("stranger")), e => e.code === "permission-denied");
  await assert.rejects(messaging({ operation: "send", id, text: "   " }, context("client")), e => e.code === "invalid-argument");
  await messaging({ operation: "send", id, text: " hello " }, context("client"));
  const first = documents.get(key).lastMessageId;
  assert.equal(documents.get(key).unread.barber, true);
  assert.equal(documents.get(`${key}/messages/${first}`).text, "hello");
  await messaging({ operation: "send", id, text: "again" }, context("client"));
  await messaging({ operation: "read", id, lastMessageId: first }, context("barber"));
  assert.equal(documents.get(key).unread.barber, true);
  await messaging({ operation: "read", id, lastMessageId: documents.get(key).lastMessageId }, context("barber"));
  assert.equal(documents.get(key).unread.barber, false);
  documents.delete("users/barber");
  await assert.rejects(messaging({ operation: "send", id, text: "hi" }, context("client")), e => e.code === "permission-denied");
});
