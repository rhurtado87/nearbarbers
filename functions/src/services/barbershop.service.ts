/**
 * Barbershop Service
 * Handles barbershop management and configuration
 */

import * as admin from "firebase-admin";
import { Barbershop, CreateBarbershopRequest, Role } from "../types";
import { ValidationError, NotFoundError } from "../utils/errors";
import { ROLE_DEFAULT_PERMISSIONS } from "../types";

const db = admin.firestore();

export class BarbershopService {
  /**
   * Create new barbershop
   */
  static async createBarbershop(
    ownerUserId: string,
    request: CreateBarbershopRequest,
    ipAddress: string,
    userAgent: string
  ): Promise<Barbershop> {
    // Validate inputs
    if (!request.name || request.name.length < 2) {
      throw new ValidationError("Barbershop name must be at least 2 characters");
    }

    if (!request.email || !request.email.includes("@")) {
      throw new ValidationError("Valid email required");
    }

    if (!request.countryCode || request.countryCode.length !== 2) {
      throw new ValidationError("Valid country code required");
    }

    // Create barbershop document
    const barbershopRef = db.collection("barbershops").doc();

    const barbershop: Barbershop = {
      id: barbershopRef.id,
      name: request.name,
      ownerUserId,
      email: request.email,
      phone: request.phone,
      address: request.address,
      city: request.city,
      region: request.region,
      postalCode: request.postalCode,
      countryCode: request.countryCode,
      timezone: request.timezone,
      logo: "",
      isActive: true,
      createdAt: new Date(),
      updatedAt: new Date(),
      settings: {
        currency: "USD",
        language: "en",
        taxId: "",
        invoicePrefix: request.name.substring(0, 3).toUpperCase(),
      },
    };

    // Start transaction
    const batch = db.batch();

    // Create barbershop
    batch.set(barbershopRef, barbershop);

    // Create OWNER membership
    const membershipRef = db.collection("memberships").doc();
    batch.set(membershipRef, {
      id: membershipRef.id,
      userId: ownerUserId,
      barbershopId: barbershop.id,
      role: Role.OWNER,
      permissions: ROLE_DEFAULT_PERMISSIONS[Role.OWNER],
      isActive: true,
      invitedAt: new Date(),
      acceptedAt: new Date(),
      invitedBy: ownerUserId,
      suspendedAt: null,
      suspendedReason: null,
      createdAt: new Date(),
      updatedAt: new Date(),
    });

    // Create audit log
    batch.set(db.collection("auditLog").doc(), {
      userId: ownerUserId,
      barbershopId: barbershop.id,
      action: "BARBERSHOP_CREATED",
      resourceType: "BARBERSHOP",
      resourceId: barbershop.id,
      oldValues: {},
      newValues: {
        name: barbershop.name,
        email: barbershop.email,
        address: barbershop.address,
      },
      ipAddress,
      userAgent,
      result: "SUCCESS",
      errorMessage: null,
      timestamp: new Date(),
      severity: "CRITICAL",
    });

    await batch.commit();

    return barbershop;
  }

  /**
   * Get barbershop by ID
   */
  static async getBarbershop(barbershopId: string): Promise<Barbershop | null> {
    const doc = await db.collection("barbershops").doc(barbershopId).get();

    if (!doc.exists) {
      return null;
    }

    return doc.data() as Barbershop;
  }

  /**
   * Update barbershop
   */
  static async updateBarbershop(
    barbershopId: string,
    updates: Partial<Barbershop>,
    userId: string,
    ipAddress: string,
    userAgent: string
  ): Promise<Barbershop> {
    const barbershop = await this.getBarbershop(barbershopId);

    if (!barbershop) {
      throw new NotFoundError("Barbershop");
    }

    const allowedFields = [
      "name",
      "email",
      "phone",
      "address",
      "city",
      "region",
      "postalCode",
      "logo",
      "settings",
    ];
    const sanitizedUpdates: any = {};

    allowedFields.forEach((field) => {
      if (field in updates) {
        sanitizedUpdates[field] = (updates as any)[field];
      }
    });

    sanitizedUpdates.updatedAt = new Date();

    // Store old values for audit
    const oldValues = {
      name: barbershop.name,
      email: barbershop.email,
      phone: barbershop.phone,
    };

    // Update barbershop
    await db.collection("barbershops").doc(barbershopId).update(sanitizedUpdates);

    // Create audit log
    await db.collection("auditLog").add({
      userId,
      barbershopId,
      action: "SETTINGS_CHANGED",
      resourceType: "BARBERSHOP",
      resourceId: barbershopId,
      oldValues,
      newValues: sanitizedUpdates,
      ipAddress,
      userAgent,
      result: "SUCCESS",
      errorMessage: null,
      timestamp: new Date(),
      severity: "CRITICAL",
    });

    const updatedDoc = await db.collection("barbershops").doc(barbershopId).get();
    return updatedDoc.data() as Barbershop;
  }

  /**
   * Get all barbershops for a user (via memberships)
   */
  static async getUserBarbershops(userId: string): Promise<Barbershop[]> {
    const memberships = await db
      .collection("memberships")
      .where("userId", "==", userId)
      .where("isActive", "==", true)
      .get();

    const barbershops: Barbershop[] = [];

    for (const doc of memberships.docs) {
      const membership = doc.data();
      const barbershop = await this.getBarbershop(membership.barbershopId);

      if (barbershop && barbershop.isActive) {
        barbershops.push(barbershop);
      }
    }

    return barbershops;
  }

  /**
   * Suspend barbershop
   */
  static async suspendBarbershop(
    barbershopId: string,
    reason: string,
    userId: string
  ): Promise<void> {
    const batch = db.batch();

    // Suspend all memberships
    const memberships = await db
      .collection("memberships")
      .where("barbershopId", "==", barbershopId)
      .get();

    memberships.docs.forEach((doc) => {
      batch.update(doc.ref, {
        isActive: false,
        suspendedAt: new Date(),
        suspendedReason: reason,
        updatedAt: new Date(),
      });
    });

    // Invalidate all sessions
    const sessions = await db
      .collection("sessions")
      .where("barbershopId", "==", barbershopId)
      .where("isActive", "==", true)
      .get();

    sessions.docs.forEach((doc) => {
      batch.update(doc.ref, {
        isActive: false,
        revokedAt: new Date(),
      });
    });

    // Create audit log
    batch.set(db.collection("auditLog").doc(), {
      userId,
      barbershopId,
      action: "BARBERSHOP_SUSPENDED",
      resourceType: "BARBERSHOP",
      resourceId: barbershopId,
      oldValues: { isActive: true },
      newValues: { isActive: false, reason },
      timestamp: new Date(),
      severity: "CRITICAL",
    });

    await batch.commit();
  }
}
