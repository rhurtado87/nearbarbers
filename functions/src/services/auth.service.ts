/**
 * Authentication Service
 * Handles user registration, login, and session management
 */

import * as admin from "firebase-admin";
import { User, RegisterRequest } from "../types";
import {
  validateEmail,
  validatePasswordStrength,
} from "../utils/helpers";
import {
  ValidationError,
  ConflictError,
  InternalError,
} from "../utils/errors";

const auth = admin.auth();
const db = admin.firestore();

export class AuthService {
  /**
   * Register new user
   */
  static async registerUser(
    request: RegisterRequest,
    ipAddress: string,
    userAgent: string
  ): Promise<{ user: User; authToken: string }> {
    // Validate inputs
    if (!validateEmail(request.email)) {
      throw new ValidationError("Invalid email format");
    }

    const passwordValidation = validatePasswordStrength(request.password);
    if (!passwordValidation.valid) {
      throw new ValidationError("Password requirements not met", {
        errors: passwordValidation.errors,
      });
    }

    if (!request.fullName || request.fullName.length < 2) {
      throw new ValidationError("Full name must be at least 2 characters");
    }

    // Check if email already exists
    try {
      await auth.getUserByEmail(request.email);
      throw new ConflictError("Email already registered");
    } catch (error: any) {
      if (error.code !== "auth/user-not-found") {
        throw error;
      }
    }

    // Create Firebase Auth user
    let firebaseUser;
    try {
      firebaseUser = await auth.createUser({
        email: request.email,
        password: request.password,
        displayName: request.fullName,
        emailVerified: false,
      });
    } catch (error: any) {
      throw new InternalError("Failed to create user account", {
        firebaseError: error.message,
      });
    }

    // Create user document
    const user: User = {
      uid: firebaseUser.uid,
      email: request.email,
      fullName: request.fullName,
      phone: request.phone || "",
      profileImage: "",
      isActive: true,
      emailVerified: false,
      createdAt: new Date(),
      updatedAt: new Date(),
      lastLogin: new Date(),
      preferredBarbershopId: null,
    };

    try {
      await db.collection("users").doc(firebaseUser.uid).set(user);
    } catch (error: any) {
      // Clean up Firebase user if document creation fails
      await auth.deleteUser(firebaseUser.uid);
      throw new InternalError("Failed to create user profile");
    }

    // Create audit log
    await db.collection("auditLog").add({
      userId: firebaseUser.uid,
      barbershopId: null,
      action: "USER_REGISTERED",
      resourceType: "USER",
      resourceId: firebaseUser.uid,
      oldValues: {},
      newValues: { email: user.email, fullName: user.fullName },
      ipAddress,
      userAgent,
      result: "SUCCESS",
      errorMessage: null,
      timestamp: new Date(),
      severity: "INFO",
    });

    // Generate custom token
    const customToken = await auth.createCustomToken(firebaseUser.uid);

    return {
      user,
      authToken: customToken,
    };
  }

  /**
   * Get user by ID
   */
  static async getUser(userId: string): Promise<User | null> {
    const doc = await db.collection("users").doc(userId).get();

    if (!doc.exists) {
      return null;
    }

    return doc.data() as User;
  }

  /**
   * Update user profile
   */
  static async updateUserProfile(
    userId: string,
    updates: Partial<User>
  ): Promise<User> {
    const allowedFields = [
      "fullName",
      "phone",
      "profileImage",
      "preferredBarbershopId",
    ];
    const sanitizedUpdates: any = {};

    allowedFields.forEach((field) => {
      if (field in updates) {
        sanitizedUpdates[field] = (updates as any)[field];
      }
    });

    sanitizedUpdates.updatedAt = new Date();

    await db.collection("users").doc(userId).update(sanitizedUpdates);

    const updatedDoc = await db.collection("users").doc(userId).get();
    return updatedDoc.data() as User;
  }

  /**
   * Create session
   */
  static async createSession(
    userId: string,
    barbershopId: string,
    ipAddress: string,
    userAgent: string
  ): Promise<{ sessionId: string; expiresAt: Date }> {
    const sessionId = admin.firestore().collection("sessions").doc().id;
    const expiresAt = new Date();
    expiresAt.setDate(expiresAt.getDate() + 30); // 30 days

    const session = {
      id: sessionId,
      userId,
      barbershopId,
      isActive: true,
      ipAddress,
      userAgent,
      createdAt: new Date(),
      expiresAt,
      lastActivityAt: new Date(),
      revokedAt: null,
    };

    await db.collection("sessions").doc(sessionId).set(session);

    return { sessionId, expiresAt };
  }

  /**
   * Invalidate all sessions for user
   */
  static async invalidateAllSessions(userId: string): Promise<void> {
    const sessions = await db
      .collection("sessions")
      .where("userId", "==", userId)
      .where("isActive", "==", true)
      .get();

    const batch = db.batch();

    sessions.docs.forEach((doc) => {
      batch.update(doc.ref, {
        isActive: false,
        revokedAt: new Date(),
      });
    });

    await batch.commit();
  }

  /**
   * Revoke specific session
   */
  static async revokeSession(sessionId: string): Promise<void> {
    await db.collection("sessions").doc(sessionId).update({
      isActive: false,
      revokedAt: new Date(),
    });
  }

  /**
   * Verify session is active
   */
  static async verifySession(sessionId: string): Promise<boolean> {
    const doc = await db.collection("sessions").doc(sessionId).get();

    if (!doc.exists) {
      return false;
    }

    const session = doc.data();
    if (!session) {
      return false;
    }
    
    return (
      session.isActive &&
      new Date(session.expiresAt) > new Date()
    );
  }
}
