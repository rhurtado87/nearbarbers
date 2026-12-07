import * as admin from "firebase-admin";
import * as functions from "firebase-functions";
import { createHash } from "crypto";

export async function messaging(input: unknown, context: functions.https.CallableContext): Promise<{ id: string }> {
  const uid = context.auth?.uid;
  if (!uid) throw new functions.https.HttpsError("unauthenticated", "Sign in to use messages.");
  if (!input || typeof input !== "object" || Array.isArray(input)) {
    throw new functions.https.HttpsError("invalid-argument", "Invalid request.");
  }
  const request = input as Record<string, unknown>;
  const db = admin.firestore();
  if (request.operation === "start") {
    const barberId = request.barberId;
    if (typeof barberId !== "string" || !barberId || barberId.length > 128 ||
        barberId.includes("/") || barberId === uid) {
      throw new functions.https.HttpsError("invalid-argument", "Invalid barber.");
    }
    const id = createHash("sha256").update(JSON.stringify([uid, barberId])).digest("hex");
    const ref = db.collection("directChats").doc(id);
    await db.runTransaction(async tx => {
      const [client, barber, profile, conversation] = await Promise.all([
        tx.get(db.collection("users").doc(uid)),
        tx.get(db.collection("users").doc(barberId)),
        tx.get(db.collection("barbers").doc(barberId)),
        tx.get(ref),
      ]);
      if (client.get("role") !== "CLIENT" || barber.get("role") !== "BARBER" || !profile.exists) {
        throw new functions.https.HttpsError("permission-denied", "A client and an existing barber profile are required.");
      }
      if (!conversation.exists) {
        const clientName = client.get("fullName");
        const barberName = profile.get("name");
        if (typeof clientName !== "string" || !clientName.trim() || typeof barberName !== "string" || !barberName.trim()) {
          throw new functions.https.HttpsError("failed-precondition", "Profile names are required.");
        }
        tx.create(ref, {
          participants: [uid, barberId], clientId: uid, barberId,
          names: { [uid]: clientName, [barberId]: barberName },
          unread: { [uid]: false, [barberId]: false },
          lastMessage: "", lastMessageId: "", updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      } else if (conversation.get("clientId") !== uid || conversation.get("barberId") !== barberId) {
        throw new functions.https.HttpsError("failed-precondition", "Invalid conversation.");
      }
    });
    return { id };
  }
  const id = request.id;
  if (typeof id !== "string" || !/^[a-f0-9]{64}$/.test(id)) {
    throw new functions.https.HttpsError("invalid-argument", "Invalid conversation.");
  }
  if (request.operation !== "send" && request.operation !== "read") {
    throw new functions.https.HttpsError("invalid-argument", "Invalid operation.");
  }
  const body = request.text;
  if (request.operation === "send" &&
      (typeof body !== "string" || !body.trim() || body.length > 1000)) {
    throw new functions.https.HttpsError("invalid-argument", "Message must contain up to 1000 characters.");
  }
  if (request.operation === "read" && typeof request.lastMessageId !== "string") {
    throw new functions.https.HttpsError("invalid-argument", "Last message ID is required.");
  }
  const ref = db.collection("directChats").doc(id);
  await db.runTransaction(async tx => {
    const conversation = await tx.get(ref);
    if (!conversation.exists || !Array.isArray(conversation.get("participants")) ||
        !conversation.get("participants").includes(uid)) {
      throw new functions.https.HttpsError("permission-denied", "Not a conversation participant.");
    }
    const clientId = conversation.get("clientId");
    const barberId = conversation.get("barberId");
    if (typeof clientId !== "string" || typeof barberId !== "string" ||
        (uid !== clientId && uid !== barberId)) {
      throw new functions.https.HttpsError("failed-precondition", "Invalid conversation.");
    }
    const [client, barber] = await Promise.all([
      tx.get(db.collection("users").doc(clientId)), tx.get(db.collection("users").doc(barberId)),
    ]);
    if (client.get("role") !== "CLIENT" || barber.get("role") !== "BARBER") {
      throw new functions.https.HttpsError("permission-denied", "Conversation accounts are unavailable.");
    }
    const unread = conversation.get("unread");
    if (!unread || typeof unread !== "object" || Array.isArray(unread)) {
      throw new functions.https.HttpsError("failed-precondition", "Invalid conversation unread state.");
    }
    if (request.operation === "read") {
      if (conversation.get("lastMessageId") === request.lastMessageId) {
        tx.update(ref, { unread: { ...unread, [uid]: false } });
      }
    } else {
      const message = ref.collection("messages").doc();
      const recipient = uid === clientId ? barberId : clientId;
      tx.create(message, { senderId: uid, text: (body as string).trim(), createdAt: admin.firestore.FieldValue.serverTimestamp() });
      tx.update(ref, {
        lastMessage: (body as string).trim(), lastMessageId: message.id,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        unread: { ...unread, [recipient]: true },
      });
    }
  });
  return { id };
}
