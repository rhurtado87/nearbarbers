/**
 * Utility Functions for Authentication & Authorization
 */

import * as crypto from "crypto";
import { RequestContext, Role, Permission } from "../types";
import { AuthenticationError, AuthorizationError } from "./errors";

/**
 * Hash a token using SHA-256
 */
export function hashToken(token: string): string {
  return crypto.createHash("sha256").update(token).digest("hex");
}

/**
 * Generate a random token
 */
export function generateToken(length: number = 32): string {
  return crypto.randomBytes(length).toString("hex");
}

/**
 * Validate token against hash
 */
export function verifyTokenHash(token: string, hash: string): boolean {
  return hashToken(token) === hash;
}

/**
 * Extract IP address from request
 */
export function getClientIp(req: any): string {
  return (
    req.headers["x-forwarded-for"]?.split(",")[0]?.trim() ||
    req.headers["x-real-ip"] ||
    req.connection?.remoteAddress ||
    "unknown"
  );
}

/**
 * Extract user agent from request
 */
export function getUserAgent(req: any): string {
  return req.headers["user-agent"] || "unknown";
}

/**
 * Validate role hierarchy for permission delegation
 */
export function canDelegatePermission(
  delegatorRole: Role,
  targetRole: Role,
  _permission: Permission
): boolean {
  // OWNER can delegate to anyone
  if (delegatorRole === Role.OWNER) {
    return true;
  }

  // MANAGER cannot delegate to OWNER
  if (delegatorRole === Role.MANAGER && targetRole === Role.OWNER) {
    return false;
  }

  // MANAGER can delegate to BARBER and ASSISTANT
  if (delegatorRole === Role.MANAGER) {
    return targetRole === Role.BARBER || targetRole === Role.ASSISTANT;
  }

  // BARBER and ASSISTANT cannot delegate
  return false;
}

/**
 * Validate role hierarchy for removal
 */
export function canRemoveMember(
  removerRole: Role,
  targetRole: Role
): boolean {
  // OWNER can remove anyone except themselves
  if (removerRole === Role.OWNER) {
    return true;
  }

  // MANAGER can remove BARBER and ASSISTANT, not OWNER or MANAGER
  if (removerRole === Role.MANAGER) {
    return targetRole === Role.BARBER || targetRole === Role.ASSISTANT;
  }

  // BARBER and ASSISTANT cannot remove anyone
  return false;
}

/**
 * Validate password strength
 */
export function validatePasswordStrength(password: string): {
  valid: boolean;
  errors: string[];
} {
  const errors: string[] = [];

  if (password.length < 8) {
    errors.push("Password must be at least 8 characters long");
  }

  if (!/[A-Z]/.test(password)) {
    errors.push("Password must contain at least one uppercase letter");
  }

  if (!/[a-z]/.test(password)) {
    errors.push("Password must contain at least one lowercase letter");
  }

  if (!/[0-9]/.test(password)) {
    errors.push("Password must contain at least one number");
  }

  if (!/[!@#$%^&*]/.test(password)) {
    errors.push("Password must contain at least one special character (!@#$%^&*)");
  }

  return {
    valid: errors.length === 0,
    errors,
  };
}

/**
 * Validate email format
 */
export function validateEmail(email: string): boolean {
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  return emailRegex.test(email);
}

/**
 * Validate phone format (basic)
 */
export function validatePhone(phone: string): boolean {
  const phoneRegex = /^[\d+\-\s()]+$/;
  return phoneRegex.test(phone) && phone.length >= 10;
}

/**
 * Ensure context has required permission
 */
export function requirePermission(
  context: RequestContext,
  permission: Permission
): void {
  if (!context.permissions.includes(permission)) {
    throw new AuthorizationError(
      `Missing required permission: ${permission}`,
      { required: permission, available: context.permissions }
    );
  }
}

/**
 * Ensure user is not suspended
 */
export function requireActiveMembership(
  isActive: boolean,
  suspendedReason?: string
): void {
  if (!isActive) {
    throw new AuthenticationError(
      "Your account has been suspended. Contact support.",
      { reason: suspendedReason }
    );
  }
}

/**
 * Generate pagination query parameters
 */
export function getPaginationParams(
  pageSize: number = 20,
  pageNumber: number = 1
): { limit: number; offset: number } {
  if (pageSize < 1) pageSize = 20;
  if (pageSize > 100) pageSize = 100;
  if (pageNumber < 1) pageNumber = 1;

  const limit = pageSize;
  const offset = (pageNumber - 1) * pageSize;

  return { limit, offset };
}

/**
 * Sanitize object for logging (remove sensitive fields)
 */
export function sanitizeForLogging(obj: any): any {
  if (!obj) return obj;

  const sensitiveFields = [
    "password",
    "token",
    "refreshToken",
    "authToken",
    "creditCard",
    "ssn",
  ];

  const sanitized = { ...obj };

  sensitiveFields.forEach((field) => {
    if (field in sanitized) {
      sanitized[field] = "***REDACTED***";
    }
  });

  return sanitized;
}
