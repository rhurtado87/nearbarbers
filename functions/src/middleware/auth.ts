/**
 * Authentication & Authorization Middleware
 */

import * as admin from "firebase-admin";
import { Request, Response, NextFunction } from "express";
import { RequestContext, Role } from "../types";
import {
  AuthenticationError,
  AuthorizationError,
  MembershipNotFoundError,
  UserSuspendedError,
} from "../utils/errors";
import { getClientIp, getUserAgent } from "../utils/helpers";

const db = admin.firestore();

/**
 * Extract and validate authentication token
 */
export async function authenticate(
  req: Request,
  res: Response,
  next: NextFunction
): Promise<void> {
  try {
    const token = req.headers.authorization?.split(" ")[1];

    if (!token) {
      throw new AuthenticationError("Missing authentication token");
    }

    const decodedToken = await admin.auth().verifyIdToken(token);

    // Attach to request for later use
    (req as any).uid = decodedToken.uid;
    (req as any).email = decodedToken.email;
    (req as any).emailVerified = decodedToken.email_verified;

    next();
  } catch (error: any) {
    if (error instanceof AuthenticationError) {
      res.status(401).json({
        success: false,
        error: {
          code: error.code,
          message: error.message,
          details: error.details,
        },
      });
    } else {
      res.status(401).json({
        success: false,
        error: {
          code: "INVALID_TOKEN",
          message: "Invalid or expired token",
        },
      });
    }
  }
}

/**
 * Authorize user for specific barbershop with role and permission
 */
export async function authorize(requiredPermission?: string) {
  return async (
    req: Request,
    res: Response,
    next: NextFunction
  ): Promise<void> => {
    try {
      const userId = (req as any).uid;
      const barbershopId = req.headers["x-barbershop-id"] as string;

      if (!userId) {
        throw new AuthenticationError("User not authenticated");
      }

      if (!barbershopId) {
        throw new AuthenticationError("Barbershop ID required");
      }

      // Get membership document
      const membershipSnapshot = await db
        .collection("memberships")
        .where("userId", "==", userId)
        .where("barbershopId", "==", barbershopId)
        .where("isActive", "==", true)
        .limit(1)
        .get();

      if (membershipSnapshot.empty) {
        throw new MembershipNotFoundError(userId, barbershopId);
      }

      const membership = membershipSnapshot.docs[0].data();

      // Check if membership is suspended
      if (!membership.isActive || membership.suspendedAt) {
        throw new UserSuspendedError(membership.suspendedReason);
      }

      // Check specific permission if required
      if (requiredPermission && !membership.permissions.includes(requiredPermission)) {
        throw new AuthorizationError(
          `Missing required permission: ${requiredPermission}`,
          { required: requiredPermission, available: membership.permissions }
        );
      }

      // Create request context
      const context: RequestContext = {
        userId,
        barbershopId,
        role: membership.role,
        permissions: membership.permissions,
        sessionId: "",
        ipAddress: getClientIp(req),
        userAgent: getUserAgent(req),
        timestamp: new Date(),
      };

      (req as any).context = context;
      next();
    } catch (error: any) {
      if (
        error instanceof AuthenticationError ||
        error instanceof AuthorizationError ||
        error instanceof MembershipNotFoundError ||
        error instanceof UserSuspendedError
      ) {
        const statusCode = error.statusCode;
        res.status(statusCode).json({
          success: false,
          error: {
            code: error.code,
            message: error.message,
            details: error.details,
          },
        });
      } else {
        res.status(500).json({
          success: false,
          error: {
            code: "INTERNAL_ERROR",
            message: "Failed to authorize request",
          },
        });
      }
    }
  };
}

/**
 * Middleware to verify email is verified
 */
export async function requireEmailVerified(
  req: Request,
  res: Response,
  next: NextFunction
): Promise<void> {
  const emailVerified = (req as any).emailVerified;

  if (!emailVerified) {
    res.status(403).json({
      success: false,
      error: {
        code: "EMAIL_NOT_VERIFIED",
        message: "Email verification required",
      },
    });
    return;
  }

  next();
}

/**
 * Middleware to check request is from same user
 */
export function requireSameUser(
  req: Request,
  res: Response,
  next: NextFunction
): void {
  const userId = (req as any).uid;
  const targetUserId = req.params.userId;

  if (userId !== targetUserId) {
    res.status(403).json({
      success: false,
      error: {
        code: "AUTHORIZATION_ERROR",
        message: "Cannot access other user's data",
      },
    });
    return;
  }

  next();
}

/**
 * Middleware to verify owner role
 */
export function requireOwnerRole(
  req: Request,
  res: Response,
  next: NextFunction
): void {
  const context = (req as any).context as RequestContext;

  if (context.role !== Role.OWNER) {
    res.status(403).json({
      success: false,
      error: {
        code: "AUTHORIZATION_ERROR",
        message: "Owner role required",
      },
    });
    return;
  }

  next();
}

/**
 * Error handler middleware
 */
export function errorHandler(
  error: any,
  _req: Request,
  res: Response,
  _next: NextFunction
): void {
  console.error("Error:", error);

  if (error instanceof AuthenticationError) {
    res.status(401).json({
      success: false,
      error: {
        code: error.code,
        message: error.message,
        details: error.details,
      },
    });
  } else if (error instanceof AuthorizationError) {
    res.status(403).json({
      success: false,
      error: {
        code: error.code,
        message: error.message,
        details: error.details,
      },
    });
  } else if (error.statusCode) {
    res.status(error.statusCode).json({
      success: false,
      error: {
        code: error.code,
        message: error.message,
        details: error.details,
      },
    });
  } else {
    res.status(500).json({
      success: false,
      error: {
        code: "INTERNAL_ERROR",
        message: "Internal server error",
      },
    });
  }
}
