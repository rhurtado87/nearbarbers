/**
 * NearBarbers Business - Type Definitions
 * Shared types for authentication, authorization, and business logic
 */

// ==================== USER TYPES ====================

export interface User {
  uid: string;
  email: string;
  fullName: string;
  phone: string;
  profileImage: string;
  isActive: boolean;
  createdAt: Date;
  updatedAt: Date;
  lastLogin: Date;
  preferredBarbershopId: string | null;
  emailVerified: boolean;
}

export interface UserProfile {
  uid: string;
  email: string;
  fullName: string;
  phone: string;
  profileImage: string;
}

// ==================== BARBERSHOP TYPES ====================

export interface Barbershop {
  id: string;
  name: string;
  ownerUserId: string;
  email: string;
  phone: string;
  address: string;
  city: string;
  region: string;
  postalCode: string;
  countryCode: string;
  timezone: string;
  logo: string;
  isActive: boolean;
  createdAt: Date;
  updatedAt: Date;
  settings: BarbershopSettings;
}

export interface BarbershopSettings {
  currency: string;
  language: string;
  taxId: string;
  invoicePrefix: string;
}

// ==================== MEMBERSHIP TYPES ====================

export enum Role {
  OWNER = "OWNER",
  MANAGER = "MANAGER",
  BARBER = "BARBER",
  ASSISTANT = "ASSISTANT",
}

export type Permission =
  | "invite_staff"
  | "remove_staff"
  | "suspend_staff"
  | "assign_roles"
  | "edit_barbershop_info"
  | "view_all_bookings"
  | "view_payments"
  | "view_audit_log";

export interface Membership {
  id: string;
  userId: string;
  barbershopId: string;
  role: Role;
  permissions: Permission[];
  isActive: boolean;
  invitedAt: Date;
  acceptedAt: Date | null;
  invitedBy: string;
  suspendedAt: Date | null;
  suspendedReason: string | null;
  createdAt: Date;
  updatedAt: Date;
}

// ==================== INVITATION TYPES ====================

export enum InvitationStatus {
  PENDING = "PENDING",
  ACCEPTED = "ACCEPTED",
  EXPIRED = "EXPIRED",
  REVOKED = "REVOKED",
}

export interface Invitation {
  id: string;
  barbershopId: string;
  email: string;
  role: Role;
  permissions: Permission[];
  invitedBy: string;
  status: InvitationStatus;
  expiresAt: Date;
  acceptedAt: Date | null;
  acceptedByUserId: string | null;
  createdAt: Date;
  token: string;
}

// ==================== ROLE PERMISSIONS ====================

export const ROLE_DEFAULT_PERMISSIONS: Record<Role, Permission[]> = {
  [Role.OWNER]: [
    "invite_staff",
    "remove_staff",
    "suspend_staff",
    "assign_roles",
    "edit_barbershop_info",
    "view_all_bookings",
    "view_payments",
    "view_audit_log",
  ],
  [Role.MANAGER]: [
    "remove_staff",
    "edit_barbershop_info",
    "view_all_bookings",
    "view_payments",
    "view_audit_log",
  ],
  [Role.BARBER]: [
    "view_all_bookings",
  ],
  [Role.ASSISTANT]: [
    "view_all_bookings",
  ],
};

// ==================== AUDIT LOG TYPES ====================

export enum AuditAction {
  USER_REGISTERED = "USER_REGISTERED",
  BARBERSHOP_CREATED = "BARBERSHOP_CREATED",
  EMPLOYEE_INVITED = "EMPLOYEE_INVITED",
  USER_SUSPENDED = "USER_SUSPENDED",
  LOGIN_SUCCESS = "LOGIN_SUCCESS",
}

export interface AuditLog {
  id: string;
  userId: string;
  barbershopId: string;
  action: AuditAction;
  resourceType: string;
  resourceId: string;
  oldValues: Record<string, any>;
  newValues: Record<string, any>;
  timestamp: Date;
  severity: "INFO" | "CRITICAL";
}

// ==================== SESSION TYPES ====================

export interface Session {
  id: string;
  userId: string;
  barbershopId: string;
  isActive: boolean;
  createdAt: Date;
  expiresAt: Date;
  revokedAt: Date | null;
}

export interface TokenPayload {
  uid: string;
  email: string;
  barbershopId: string;
  role: Role;
  permissions: Permission[];
  sessionId: string;
  iat: number;
  exp: number;
}

// ==================== API REQUEST/RESPONSE ====================

export interface RegisterRequest {
  email: string;
  password: string;
  fullName: string;
  phone: string;
}

export interface CreateBarbershopRequest {
  name: string;
  email: string;
  phone: string;
  address: string;
  city: string;
  region: string;
  postalCode: string;
  countryCode: string;
  timezone: string;
}

export interface InviteEmployeeRequest {
  email: string;
  role: Role;
  permissions?: Permission[];
}

export interface AuthResponse {
  success: boolean;
  message: string;
  authToken?: string;
  refreshToken?: string;
  user?: UserProfile;
  memberships?: Membership[];
}

export interface RequestContext {
  userId: string;
  barbershopId: string;
  role: Role;
  permissions: Permission[];
  sessionId: string;
  ipAddress: string;
  userAgent: string;
  timestamp: Date;
}
