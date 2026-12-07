const { test, after } = require("node:test");
const assert = require("node:assert/strict");
const admin = require("firebase-admin");
admin.initializeApp({ projectId: "demo-nearbarbers" });
after(async () => admin.app().delete());
const { messaging } = require("../lib/messaging");
const context = uid => ({ auth: { uid, token: {} } });

test("message transactions persist and protect unread state", async () => {
  const db = admin.firestore();
  await Promise.all([
    db.doc("users/clientTest").set({ role: "CLIENT", fullName: "Client" }),
    db.doc("users/barberTest").set({ role: "BARBER" }),
    db.doc("barbers/barberTest").set({ name: "Barber" }),
  ]);
  const { id } = await messaging({ operation: "start", barberId: "barberTest" }, context("clientTest"));
  const conversation = db.doc(`directChats/${id}`);
  await messaging({ operation: "send", id, text: "First" }, context("clientTest"));
  const first = (await conversation.get()).get("lastMessageId");
  await messaging({ operation: "send", id, text: "Second" }, context("clientTest"));
  await messaging({ operation: "read", id, lastMessageId: first }, context("barberTest"));
  const latest = await conversation.get();
  assert.equal(latest.get("unread.barberTest"), true);
  assert.equal((await conversation.collection("messages").get()).size, 2);
  await assert.rejects(messaging({ operation: "read", id, lastMessageId: latest.get("lastMessageId") }, context("stranger")),
    error => error.code === "permission-denied");
  await messaging({ operation: "read", id, lastMessageId: latest.get("lastMessageId") }, context("barberTest"));
  assert.equal((await conversation.get()).get("unread.barberTest"), false);
});
