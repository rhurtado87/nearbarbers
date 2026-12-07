/**
 * Custom Errors for Business Logic
 */

export class AppError extends Error {
  constructor(
    public code: string,
    public statusCode: number,
    message: string,
    public details?: Record<string, any>
  ) {
    super(message);
    this.name = "AppError";
  }
}

export class AuthenticationError extends AppError {
  constructor(message = "Authentication required", details?: Record<string, any>) {
    super("AUTHENTICATION_ERROR", 401, message, details);
  }
}

export class AuthorizationError extends AppError {
  constructor(message = "Insufficient permissions", details?: Record<string, any>) {
    super("AUTHORIZATION_ERROR", 403, message, details);
  }
}

export class NotFoundError extends AppError {
  constructor(resource: string, details?: Record<string, any>) {
    super("NOT_FOUND", 404, `${resource} not found`, details);
  }
}

export class ValidationError extends AppError {
  constructor(message: string, details?: Record<string, any>) {
    super("VALIDATION_ERROR", 400, message, details);
  }
}

export class ConflictError extends AppError {
  constructor(message: string, details?: Record<string, any>) {
    super("CONFLICT_ERROR", 409, message, details);
  }
}

export class InternalError extends AppError {
  constructor(message = "Internal server error", details?: Record<string, any>) {
    super("INTERNAL_ERROR", 500, message, details);
  }
}

export class MembershipNotFoundError extends NotFoundError {
  constructor(userId: string, barbershopId: string) {
    super("Membership", { userId, barbershopId });
  }
}

export class UserSuspendedError extends AuthenticationError {
  constructor(reason?: string) {
    super("Account suspended. Contact support.", { reason });
  }
}

export class InvalidInvitationError extends ValidationError {
  constructor(reason: string) {
    super(`Invalid invitation: ${reason}`);
  }
}
