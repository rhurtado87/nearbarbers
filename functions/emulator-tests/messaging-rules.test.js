const { test, after } = require("node:test");
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { doc, getDoc, getDocs, setDoc, updateDoc, collection, query, where } = require("firebase/firestore");

test("conversation and message access is restricted to participants and writes are server-only", async () => {
  const env = await initializeTestEnvironment({ projectId: "demo-nearbarbers" });
  after(async () => env.cleanup());
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await setDoc(doc(db, "directChats/chat"), {
      participants: ["client", "barber"], clientId: "client", barberId: "barber",
      names: { client: "Client", barber: "Barber" }, unread: { client: false, barber: true },
      lastMessage: "hello", lastMessageId: "message",
    });
    await setDoc(doc(db, "directChats/chat/messages/message"), { senderId: "client", text: "hello" });
    await setDoc(doc(db, "users/client"), { role: "CLIENT" });
    await setDoc(doc(db, "users/barber"), { role: "BARBER" });
    await setDoc(doc(db, "users/stranger"), { role: "CLIENT" });
  });
  const client = env.authenticatedContext("client").firestore();
  const barber = env.authenticatedContext("barber").firestore();
  const stranger = env.authenticatedContext("stranger").firestore();
  const anonymous = env.unauthenticatedContext().firestore();
  await assertSucceeds(getDoc(doc(client, "directChats/chat")));
  await assertSucceeds(getDoc(doc(barber, "directChats/chat/messages/message")));
  await assertSucceeds(getDocs(query(collection(client, "directChats"), where("clientId", "==", "client"))));
  await assertSucceeds(getDocs(query(collection(barber, "directChats"), where("barberId", "==", "barber"))));
  await assertFails(getDoc(doc(stranger, "directChats/chat")));
  await assertFails(getDoc(doc(stranger, "directChats/chat/messages/message")));
  await assertFails(getDoc(doc(anonymous, "directChats/chat")));
  await assertFails(getDocs(collection(client, "directChats")));
  await assertFails(updateDoc(doc(client, "directChats/chat"), { unread: { client: false, barber: false } }));
  await assertFails(setDoc(doc(client, "directChats/chat/messages/fake"), { senderId: "client", text: "fake" }));
  await assertFails(setDoc(doc(stranger, "directChats/new"), { participants: ["client", "stranger"] }));
});
