import * as admin from "firebase-admin";
import * as functions from "firebase-functions";

type ContentType = "event" | "product";
type Operation = "create" | "update" | "publish" | "delete";

function text(value: unknown, name: string, max: number, required = false): string {
  if (typeof value !== "string" || value.length > max || (required && !value.trim())) {
    throw new functions.https.HttpsError("invalid-argument", `Invalid ${name}.`);
  }
  return value.trim();
}

function httpsUrl(value: unknown, name: string): string {
  const result = text(value, name, 2048);
  if (result) {
    let url: URL;
    try {
      url = new URL(result);
    } catch {
      throw new functions.https.HttpsError("invalid-argument", `Invalid ${name}.`);
    }
    if (url.protocol !== "https:" || !url.hostname) {
      throw new functions.https.HttpsError("invalid-argument", `${name} must be an HTTPS URL.`);
    }
  }
  return result;
}

function parseContent(type: ContentType, value: unknown): Record<string, unknown> {
  if (!value || typeof value !== "object" || Array.isArray(value)) {
    throw new functions.https.HttpsError("invalid-argument", "Content is required.");
  }
  const data = value as Record<string, unknown>;
  if (type === "event") {
    return {
      type: "EVENT",
      title: text(data.title, "title", 100, true),
      description: text(data.description, "description", 1500),
      providerName: text(data.providerName, "provider", 100),
      imageUrl: httpsUrl(data.imageUrl, "image URL"),
      location: text(data.location, "location", 160),
      dateLabel: text(data.dateLabel, "date", 80),
      actionUrl: httpsUrl(data.actionUrl, "event URL"),
    };
  }
  if (!Number.isSafeInteger(data.priceMinor) || (data.priceMinor as number) < 0 ||
      (data.priceMinor as number) > 100000000 || !["USD", "MXN"].includes(data.currency as string)) {
    throw new functions.https.HttpsError("invalid-argument", "Invalid product price or currency.");
  }
  return {
    name: text(data.name, "name", 100, true),
    description: text(data.description, "description", 1500),
    imageUrl: httpsUrl(data.imageUrl, "image URL"),
    priceMinor: data.priceMinor,
    currency: data.currency,
  };
}

export async function manageAdminContent(
  input: unknown,
  context: functions.https.CallableContext
): Promise<{ id: string }> {
  const auth = context.auth;
  if (!auth || auth.token.email_verified !== true ||
      typeof auth.token.email !== "string" ||
      auth.token.email.toLowerCase() !== "zero3095@hotmail.com") {
    throw new functions.https.HttpsError("permission-denied", "Verified administrator access is required.");
  }
  if (!input || typeof input !== "object" || Array.isArray(input)) {
    throw new functions.https.HttpsError("invalid-argument", "Invalid request.");
  }
  const request = input as Record<string, unknown>;
  if (!["event", "product"].includes(request.type as string) ||
      !["create", "update", "publish", "delete"].includes(request.operation as string)) {
    throw new functions.https.HttpsError("invalid-argument", "Invalid content type or operation.");
  }
  const type = request.type as ContentType;
  const operation = request.operation as Operation;
  const collection = admin.firestore().collection(type === "event" ? "academyContent" : "shopProducts");
  let doc: admin.firestore.DocumentReference;
  if (operation === "create") {
    doc = collection.doc();
  } else {
    const id = text(request.id, "ID", 200, true);
    if (id.includes("/")) {
      throw new functions.https.HttpsError("invalid-argument", "Invalid ID.");
    }
    doc = collection.doc(id);
  }
  const content = operation === "create" || operation === "update" ? parseContent(type, request.content) : null;
  if (operation === "publish" && typeof request.published !== "boolean") {
    throw new functions.https.HttpsError("invalid-argument", "Published must be a boolean.");
  }
  const audit = admin.firestore().collection("adminContentAudit").doc();
  await admin.firestore().runTransaction(async transaction => {
    const existing = await transaction.get(doc);
    if (operation !== "create" && !existing.exists) {
      throw new functions.https.HttpsError("not-found", "Content not found.");
    }
    if (type === "event" && existing.exists && existing.get("type") !== "EVENT") {
      throw new functions.https.HttpsError("failed-precondition", "Only events can be changed here.");
    }
    const now = Date.now();
    if (operation === "create") {
      transaction.create(doc, {
        ...content,
        ...(type === "event" ? { tags: [], order: 0 } : {}),
        published: false,
        createdAtMillis: now,
        updatedAtMillis: now,
      });
    } else if (operation === "update") {
      transaction.update(doc, { ...content, updatedAtMillis: now });
    } else if (operation === "publish") {
      transaction.update(doc, { published: request.published, updatedAtMillis: now });
    } else {
      transaction.delete(doc);
    }
    transaction.create(audit, {
      actorUid: auth.uid,
      type,
      itemId: doc.id,
      operation,
      ...(operation === "publish" ? { published: request.published } : {}),
      timestamp: admin.firestore.FieldValue.serverTimestamp(),
    });
  });
  return { id: doc.id };
}
