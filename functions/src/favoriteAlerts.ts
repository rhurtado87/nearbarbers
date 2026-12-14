import * as admin from "firebase-admin";
import * as functions from "firebase-functions";
import { createHash } from "crypto";

type FavoriteKind = "BARBER" | "TEACHER";

export async function publishFavoriteAlerts(
  before: FirebaseFirestore.DocumentData,
  after: FirebaseFirestore.DocumentData,
  providerId: string,
  eventId: string,
  eventTime: string,
): Promise<void> {
  const changes: FavoriteKind[] = [];
  if (before.isWorkingToday !== true && after.isWorkingToday === true) changes.push("BARBER");
  if (before.isTeachingToday !== true && after.isTeachingToday === true) changes.push("TEACHER");
  if (!changes.length) return;
  const name = after.name;
  if (typeof name !== "string" || !name.trim()) throw new Error("Public provider name is missing.");
  const db = admin.firestore();
  if (changes.includes("TEACHER")) {
    const verification = await db.doc(`teacherVerifications/${providerId}`).get();
    if (verification.get("status") !== "APPROVED") changes.splice(changes.indexOf("TEACHER"), 1);
  }
  const timestamp = Date.parse(eventTime);
  if (!Number.isFinite(timestamp)) throw new Error("Invalid event time.");
  if (Date.now() - timestamp > 86400000) return;
  const current = await db.doc(`barbers/${providerId}`).get();
  if (!current.exists) return;
  if (current.get("isWorkingToday") !== true && changes.includes("BARBER")) changes.splice(changes.indexOf("BARBER"), 1);
  if (current.get("isTeachingToday") !== true && changes.includes("TEACHER")) changes.splice(changes.indexOf("TEACHER"), 1);
  if (!changes.length) return;
  let cursor: FirebaseFirestore.QueryDocumentSnapshot | undefined;
  do {
    let query = db.collection("favorites").where("providerId", "==", providerId)
      .orderBy(admin.firestore.FieldPath.documentId()).limit(200);
    if (cursor) query = query.startAfter(cursor);
    const page = await query.get();
    for (const favorite of page.docs) {
      const { clientId, kind, alertsEnabled } = favorite.data();
      if (typeof clientId !== "string" || !changes.includes(kind) || alertsEnabled !== true) continue;
      const alertId = createHash("sha256").update(JSON.stringify([eventId, favorite.id])).digest("hex");
      try {
        await db.doc(`users/${clientId}/favoriteAlerts/${alertId}`).create({
          providerId, providerName: name.trim(), kind, favoriteId: favorite.id,
          createdAt: admin.firestore.Timestamp.fromMillis(timestamp),
        });
      } catch (error) {
        if ((error as { code?: number }).code !== 6) throw error;
      }
    }
    cursor = page.size === 200 ? page.docs[page.docs.length - 1] : undefined;
  } while (cursor);
}

export async function sendFavoriteAlert(
  alertId: string,
  clientId: string,
  alert: FirebaseFirestore.DocumentData,
): Promise<void> {
  const db = admin.firestore();
  const createdAt = alert.createdAt;
  if (!(createdAt instanceof admin.firestore.Timestamp) || Date.now() - createdAt.toMillis() > 86400000) return;
  if (typeof alert.favoriteId !== "string") throw new Error("Invalid favorite alert.");
  const favorite = await db.collection("favorites").doc(alert.favoriteId).get();
  if (!favorite.exists || favorite.get("clientId") !== clientId || favorite.get("alertsEnabled") !== true) return;
  const devices = await db.collection(`users/${clientId}/notificationDevices`).get();
  for (let start = 0; start < devices.size; start += 500) {
    const docs = devices.docs.slice(start, start + 500);
    const tokens = docs.map(doc => doc.get("token"));
    if (tokens.some(token => typeof token !== "string" || !token)) throw new Error("Invalid device token.");
    const result = await admin.messaging().sendEachForMulticast({
      tokens,
      data: { favoriteAlertId: alertId },
      android: { priority: "high", ttl: 86400000 },
    });
    let retry = false;
    await Promise.all(result.responses.map(async (response, index) => {
      if (response.success) return;
      const code = response.error?.code;
      if (code === "messaging/registration-token-not-registered" || code === "messaging/invalid-registration-token") {
        await docs[index].ref.delete();
      } else {
        functions.logger.error("Favorite notification delivery failed", { code });
        retry = true;
      }
    }));
    if (retry) throw new Error("Favorite notification delivery failed.");
  }
}
