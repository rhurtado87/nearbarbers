import * as admin from "firebase-admin";
import * as functions from "firebase-functions";

type Schedule = { days: number[]; start: string; end: string; timeZone: string };
type Reservation = { id: string; start: number; end: number };
type Service = { name: string; price: number; durationMinutes: number };

function fail(message: string): never {
  throw new functions.https.HttpsError("invalid-argument", message);
}

function object(value: unknown): Record<string, unknown> {
  if (!value || typeof value !== "object" || Array.isArray(value)) fail("Invalid request.");
  return value as Record<string, unknown>;
}

function uid(context: functions.https.CallableContext): string {
  if (!context.auth) throw new functions.https.HttpsError("unauthenticated", "Sign in first.");
  return context.auth.uid;
}

function id(value: unknown): string {
  if (typeof value !== "string" || !value || value.length > 200 || value.includes("/") || value === "." || value === "..") fail("Invalid ID.");
  return value as string;
}

function time(value: unknown): number {
  if (typeof value !== "string" || !/^([01]\d|2[0-3]):[0-5]\d$/.test(value)) fail("Use 24-hour times, such as 09:00.");
  const [hours, minutes] = (value as string).split(":").map(Number);
  return hours * 60 + minutes;
}

function scheduleFrom(value: unknown): Schedule {
  const input = object(value);
  if (!Array.isArray(input.days) || input.days.length > 7 ||
      input.days.some(day => !Number.isInteger(day) || day < 1 || day > 7) ||
      new Set(input.days).size !== input.days.length) fail("Select valid weekdays.");
  if (time(input.start) >= time(input.end)) fail("End time must be after start time.");
  if (typeof input.timeZone !== "string" || input.timeZone.length > 100 ||
      (input.timeZone !== "UTC" && !input.timeZone.includes("/"))) fail("Select a valid IANA time zone.");
  try { new Intl.DateTimeFormat("en-US", { timeZone: input.timeZone as string }); }
  catch (error) {
    if (error instanceof RangeError) fail("Select a valid IANA time zone.");
    throw error;
  }
  return { days: input.days as number[], start: input.start as string, end: input.end as string, timeZone: input.timeZone as string };
}

function servicesFrom(value: unknown): Service[] {
  if (value === undefined) return [];
  if (!Array.isArray(value) || value.length > 20) {
    throw new functions.https.HttpsError("failed-precondition", "The barber needs to correct their services.");
  }
  return value.map(entry => {
    const service = object(entry);
    if (typeof service.name !== "string" || !service.name.trim() || service.name.length > 80 ||
        typeof service.price !== "number" || !Number.isFinite(service.price) || service.price < 0 || service.price > 100000 ||
        !Number.isInteger(service.durationMinutes) || (service.durationMinutes as number) < 1 ||
        (service.durationMinutes as number) > 1440) {
      throw new functions.https.HttpsError("failed-precondition", "The barber needs to correct their services.");
    }
    return { name: service.name, price: service.price, durationMinutes: service.durationMinutes } as Service;
  });
}

const formatters = new Map<string, Intl.DateTimeFormat>();
function localParts(timestamp: number, zone: string): { date: string; minute: number; weekday: number } {
  let formatter = formatters.get(zone);
  if (!formatter) {
    formatter = new Intl.DateTimeFormat("en-CA", {
      timeZone: zone, year: "numeric", month: "2-digit", day: "2-digit",
      hour: "2-digit", minute: "2-digit", hourCycle: "h23",
    });
    formatters.set(zone, formatter);
  }
  const parts = formatter.formatToParts(timestamp);
  const part = (type: string) => parts.find(item => item.type === type)!.value;
  const date = `${part("year")}-${part("month")}-${part("day")}`;
  const weekday = new Date(`${date}T00:00:00Z`).getUTCDay() || 7;
  return { date, minute: Number(part("hour")) * 60 + Number(part("minute")), weekday };
}

function validDate(value: unknown): string {
  if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value) ||
      !Number.isFinite(Date.parse(`${value}T00:00:00Z`)) ||
      new Date(`${value}T00:00:00Z`).toISOString().slice(0, 10) !== value) fail("Select a valid date.");
  return value as string;
}

function dayInHorizon(date: string, zone: string, now: number): boolean {
  const today = localParts(now, zone).date;
  const distance = (Date.parse(`${date}T00:00:00Z`) - Date.parse(`${today}T00:00:00Z`)) / 86400000;
  return distance >= 0 && distance < 30;
}

function validStart(start: number, duration: number, schedule: Schedule, now: number): boolean {
  if (!Number.isSafeInteger(start) || start <= now || start % 60000 !== 0) return false;
  const first = localParts(start, schedule.timeZone);
  if (!dayInHorizon(first.date, schedule.timeZone, now) || !schedule.days.includes(first.weekday) ||
      first.minute % 30 !== 0) return false;
  const begin = time(schedule.start);
  const end = time(schedule.end);
  // Elapsed minutes must all fall inside working hours, including across clock changes.
  for (let offset = 0; offset < duration; offset++) {
    const current = localParts(start + offset * 60000, schedule.timeZone);
    if (current.date !== first.date || current.minute < begin || current.minute >= end) return false;
  }
  return true;
}

function reservationsFrom(value: unknown): Reservation[] {
  if (value === undefined) return [];
  if (!Array.isArray(value)) throw new functions.https.HttpsError("failed-precondition", "Booking availability is invalid.");
  return value.map(item => {
    const entry = object(item);
    if (typeof entry.id !== "string" || !Number.isSafeInteger(entry.start) || !Number.isSafeInteger(entry.end) ||
        (entry.end as number) <= (entry.start as number)) {
      throw new functions.https.HttpsError("failed-precondition", "Booking availability is invalid.");
    }
    return entry as Reservation;
  });
}

function isFree(start: number, duration: number, reservations: Reservation[]): boolean {
  const end = start + duration * 60000;
  return reservations.every(item => start >= item.end || end <= item.start);
}

function includeExisting(reservations: Reservation[], appointments: FirebaseFirestore.QuerySnapshot, now: number): Reservation[] {
  const result = reservations.slice();
  const known = new Set(result.map(entry => entry.id));
  for (const appointment of appointments.docs) {
    if (known.has(appointment.id) || !["PENDING", "APPROVED"].includes(appointment.get("status"))) continue;
    const starts = appointment.get("startsAt");
    if (!(starts instanceof admin.firestore.Timestamp)) {
      throw new functions.https.HttpsError("failed-precondition", "An existing appointment has invalid timing. Contact support.");
    }
    const start = starts.toMillis();
    if (start + 1440 * 60000 <= now) continue;
    const duration = appointment.get("durationMinutes");
    if (!Number.isInteger(duration) || duration < 1 || duration > 1440) {
      throw new functions.https.HttpsError("failed-precondition", "An existing appointment needs a duration before booking can be enabled.");
    }
    result.push({ id: appointment.id, start, end: start + duration * 60000 });
  }
  return result;
}

async function requireRole(db: FirebaseFirestore.Firestore, userId: string, role: string): Promise<FirebaseFirestore.DocumentSnapshot> {
  const user = await db.collection("users").doc(userId).get();
  if (user.get("role") !== role) throw new functions.https.HttpsError("permission-denied", `${role} account required.`);
  return user;
}

export async function booking(input: unknown, context: functions.https.CallableContext): Promise<unknown> {
  const userId = uid(context);
  const request = object(input);
  const db = admin.firestore();
  if (request.operation === "getSchedule" || request.operation === "saveSchedule") {
    await requireRole(db, userId, "BARBER");
    const ref = db.collection("bookingSchedules").doc(userId);
    if (request.operation === "getSchedule") {
      const snap = await ref.get();
      return { schedule: snap.exists ? scheduleFrom(snap.data()) : null };
    }
    const schedule = scheduleFrom(request.schedule);
    const profile = await db.collection("barbers").doc(userId).get();
    if (!profile.exists) throw new functions.https.HttpsError("failed-precondition", "Create your public profile first.");
    await ref.set(schedule);
    return { schedule };
  }

  if (request.operation === "cancel") {
    const appointmentId = id(request.id);
    const ref = db.collection("appointments").doc(appointmentId);
    const audit = db.collection("appointmentAudit").doc();
    await db.runTransaction(async tx => {
      const [user, appointment] = await Promise.all([tx.get(db.collection("users").doc(userId)), tx.get(ref)]);
      if (user.get("role") !== "CLIENT" || !appointment.exists || appointment.get("userId") !== userId) {
        throw new functions.https.HttpsError("permission-denied", "Appointment access denied.");
      }
      if (!["PENDING", "APPROVED"].includes(appointment.get("status"))) {
        throw new functions.https.HttpsError("failed-precondition", "This appointment cannot be cancelled.");
      }
      const lockRef = db.collection("bookingLocks").doc(id(appointment.get("barberId")));
      const lock = await tx.get(lockRef);
      const reservations = reservationsFrom(lock.get("reservations"));
      tx.set(lockRef, { reservations: reservations.filter(entry => entry.id !== appointmentId) });
      tx.update(ref, { status: "CANCELLED", statusUpdatedAtMillis: Date.now() });
      tx.create(audit, { actorUid: userId, appointmentId, operation: "CANCELLED", timestamp: admin.firestore.FieldValue.serverTimestamp() });
    });
    return {};
  }

  await requireRole(db, userId, "CLIENT");
  const barberId = id(request.barberId);
  const profileRef = db.collection("barbers").doc(barberId);
  const scheduleRef = db.collection("bookingSchedules").doc(barberId);
  const lockRef = db.collection("bookingLocks").doc(barberId);
  if (request.operation === "getOptions") {
    const [profile, schedule] = await Promise.all([profileRef.get(), scheduleRef.get()]);
    if (!profile.exists) throw new functions.https.HttpsError("not-found", "Barber profile not found.");
    return { name: profile.get("name"), services: servicesFrom(profile.get("publicServices")),
      schedule: schedule.exists ? scheduleFrom(schedule.data()) : null };
  }
  if (request.operation === "getSlots") {
    const date = validDate(request.date);
    if (!Number.isInteger(request.durationMinutes) || (request.durationMinutes as number) < 1 ||
        (request.durationMinutes as number) > 1440) fail("Invalid service duration.");
    const [scheduleDoc, lock, appointments] = await Promise.all([
      scheduleRef.get(), lockRef.get(), db.collection("appointments").where("barberId", "==", barberId).get(),
    ]);
    if (!scheduleDoc.exists) return { slots: [] };
    const schedule = scheduleFrom(scheduleDoc.data());
    const now = Date.now();
    if (!dayInHorizon(date, schedule.timeZone, now)) fail("Select a date within the next 30 days.");
    const reservations = includeExisting(reservationsFrom(lock.get("reservations")), appointments, now);
    const midnight = Date.parse(`${date}T00:00:00Z`);
    const slots: number[] = [];
    for (let instant = midnight - 14 * 3600000; instant <= midnight + 38 * 3600000; instant += 15 * 60000) {
      if (localParts(instant, schedule.timeZone).date === date &&
          validStart(instant, request.durationMinutes as number, schedule, now) &&
          isFree(instant, request.durationMinutes as number, reservations)) slots.push(instant);
    }
    return { slots };
  }
  if (request.operation === "request") {
    if (!Number.isInteger(request.serviceIndex) || (request.serviceIndex as number) < 0 ||
        !Number.isSafeInteger(request.startsAt)) fail("Select a service and time.");
    const requestedService = object(request.service);
    const appointment = db.collection("appointments").doc();
    const audit = db.collection("appointmentAudit").doc();
    await db.runTransaction(async tx => {
      const [user, barber, profile, scheduleDoc, lock, appointments] = await Promise.all([
        tx.get(db.collection("users").doc(userId)), tx.get(db.collection("users").doc(barberId)),
        tx.get(profileRef), tx.get(scheduleRef), tx.get(lockRef),
        tx.get(db.collection("appointments").where("barberId", "==", barberId)),
      ]);
      if (user.get("role") !== "CLIENT" || barber.get("role") !== "BARBER") {
        throw new functions.https.HttpsError("permission-denied", "Account unavailable.");
      }
      if (!profile.exists || !scheduleDoc.exists) throw new functions.https.HttpsError("failed-precondition", "This barber has not set a schedule.");
      const clientName = user.get("name");
      const barberName = profile.get("name");
      if (typeof clientName !== "string" || !clientName.trim() || clientName.length > 150 ||
          typeof barberName !== "string" || !barberName.trim() || barberName.length > 150) {
        throw new functions.https.HttpsError("failed-precondition", "A valid account and barber name are required.");
      }
      const service = servicesFrom(profile.get("publicServices"))[request.serviceIndex as number];
      if (!service || service.name !== requestedService.name || service.price !== requestedService.price ||
          service.durationMinutes !== requestedService.durationMinutes) {
        throw new functions.https.HttpsError("failed-precondition", "The service changed. Reload and try again.");
      }
      const startsAt = request.startsAt as number;
      const now = Date.now();
      const schedule = scheduleFrom(scheduleDoc.data());
      const reservations = includeExisting(reservationsFrom(lock.get("reservations")).filter(entry => entry.end > now), appointments, now);
      if (!validStart(startsAt, service.durationMinutes, schedule, now) || !isFree(startsAt, service.durationMinutes, reservations)) {
        throw new functions.https.HttpsError("failed-precondition", "That time is no longer available.");
      }
      reservations.push({ id: appointment.id, start: startsAt, end: startsAt + service.durationMinutes * 60000 });
      tx.set(lockRef, { reservations });
      tx.create(appointment, { barberId, userId, clientName, barberName, serviceName: service.name,
        price: service.price, durationMinutes: service.durationMinutes, timeZone: schedule.timeZone,
        startsAt: admin.firestore.Timestamp.fromMillis(startsAt), status: "PENDING",
        createdAt: admin.firestore.FieldValue.serverTimestamp() });
      tx.create(audit, { actorUid: userId, appointmentId: appointment.id, operation: "REQUESTED",
        timestamp: admin.firestore.FieldValue.serverTimestamp() });
    });
    return { id: appointment.id };
  }
  fail("Invalid operation.");
}

export { reservationsFrom, validStart };
