/**
 * Membership Service
 * Handles roles, permissions, and user memberships in barbershops
 */

import * as admin from "firebase-admin";
import { Membership, Role, Permission, Invitation, InvitationStatus } from "../types";
import {
  ValidationError,
  NotFoundError,
  ConflictError,
  AuthorizationError,
} from "../utils/errors";
import { generateToken, hashToken, canRemoveMember, canDelegatePermission } from "../utils/helpers";
import { ROLE_DEFAULT_PERMISSIONS } from "../types";

const db = admin.firestore();

export class MembershipService {
  /**
   * Get membership
   */
  static async getMembership(
    userId: string,
    barbershopId: string
  ): Promise<Membership | null> {
    const doc = await db
      .collection("memberships")
      .where("userId", "==", userId)
      .where("barbershopId", "==", barbershopId)
      .limit(1)
      .get();

    if (doc.empty) {
      return null;
    }

    return doc.docs[0].data() as Membership;
  }

  /**
   * Get all members of a barbershop
   */
  static async getBarbershopMembers(barbershopId: string): Promise<Membership[]> {
    const memberships = await db
      .collection("memberships")
      .where("barbershopId", "==", barbershopId)
      .where("isActive", "==", true)
      .get();

    return memberships.docs.map((doc) => doc.data() as Membership);
  }

  /**
   * Invite employee to barbershop
   */
  static async inviteEmployee(
    barbershopId: string,
    email: string,
    role: Role,
    permissions: Permission[],
    invitedByUserId: string,
    ipAddress: string,
    userAgent: string
  ): Promise<Invitation> {
    // Validate email
    if (!email.includes("@")) {
      throw new ValidationError("Invalid email format");
    }

    // Check if user already has membership
    const auth = admin.auth();
    let existingUser;
    try {
      existingUser = await auth.getUserByEmail(email);
    } catch (error: any) {
      if (error.code !== "auth/user-not-found") {
        throw error;
      }
    }

    if (existingUser) {
      const existing = await this.getMembership(existingUser.uid, barbershopId);
      if (existing) {
        throw new ConflictError("User already has membership in this barbershop");
      }
    }

    // Validate permissions based on role
    const defaultPermissions = ROLE_DEFAULT_PERMISSIONS[role];
    const finalPermissions = permissions || defaultPermissions;

    // Check if inviter can delegate these permissions
    for (const permission of finalPermissions) {
      if (!defaultPermissions.includes(permission)) {
        throw new AuthorizationError(
          `Cannot assign ${permission} to ${role} role`
        );
      }
    }

    // Create invitation
    const invitationRef = db.collection("invitations").doc();
    const token = generateToken(32);
    const tokenHash = hashToken(token);

    const invitation: Invitation = {
      id: invitationRef.id,
      barbershopId,
      email,
      role,
      permissions: finalPermissions,
      invitedBy: invitedByUserId,
      status: InvitationStatus.PENDING,
      expiresAt: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000), // 7 days
      acceptedAt: null,
      acceptedByUserId: null,
      createdAt: new Date(),
      token: tokenHash,
    };

    // Store invitation
    await invitationRef.set(invitation);

    // Create audit log
    await db.collection("auditLog").add({
      userId: invitedByUserId,
      barbershopId,
      action: "EMPLOYEE_INVITED",
      resourceType: "INVITATION",
      resourceId: invitationRef.id,
      oldValues: {},
      newValues: {
        email,
        role,
        permissions: finalPermissions,
      },
      ipAddress,
      userAgent,
      result: "SUCCESS",
      errorMessage: null,
      timestamp: new Date(),
      severity: "INFO",
    });

    // Return invitation with token (token shown only once)
    return { ...invitation, token };
  }

  /**
   * Accept invitation and create membership
   */
  static async acceptInvitation(
    invitationId: string,
    token: string,
    userId: string,
    ipAddress: string,
    userAgent: string
  ): Promise<Membership> {
    // Get invitation
    const invitationDoc = await db.collection("invitations").doc(invitationId).get();

    if (!invitationDoc.exists) {
      throw new NotFoundError("Invitation");
    }

    const invitation = invitationDoc.data() as Invitation;

    // Validate token
    if (hashToken(token) !== invitation.token) {
      throw new ValidationError("Invalid invitation token");
    }

    // Check if expired
    if (new Date(invitation.expiresAt) < new Date()) {
      throw new ValidationError("Invitation has expired");
    }

    // Check if already accepted
    if (invitation.status !== InvitationStatus.PENDING) {
      throw new ConflictError("Invitation has already been used");
    }

    // Create membership
    const membershipRef = db.collection("memberships").doc();
    const membership: Membership = {
      id: membershipRef.id,
      userId,
      barbershopId: invitation.barbershopId,
      role: invitation.role,
      permissions: invitation.permissions,
      isActive: true,
      invitedAt: invitation.createdAt,
      acceptedAt: new Date(),
      invitedBy: invitation.invitedBy,
      suspendedAt: null,
      suspendedReason: null,
      createdAt: new Date(),
      updatedAt: new Date(),
    };

    const batch = db.batch();

    // Create membership
    batch.set(membershipRef, membership);

    // Update invitation
    batch.update(invitationDoc.ref, {
      status: InvitationStatus.ACCEPTED,
      acceptedAt: new Date(),
      acceptedByUserId: userId,
    });

    // Create audit log
    batch.set(db.collection("auditLog").doc(), {
      userId,
      barbershopId: invitation.barbershopId,
      action: "INVITATION_ACCEPTED",
      resourceType: "MEMBERSHIP",
      resourceId: membershipRef.id,
      oldValues: {},
      newValues: {
        role: invitation.role,
        permissions: invitation.permissions,
      },
      ipAddress,
      userAgent,
      result: "SUCCESS",
      errorMessage: null,
      timestamp: new Date(),
      severity: "INFO",
    });

    await batch.commit();

    return membership;
  }

  /**
   * Suspend user (remove from barbershop)
   */
  static async suspendMember(
    barbershopId: string,
    targetUserId: string,
    removerUserId: string,
    removerRole: Role,
    reason: string,
    ipAddress: string,
    userAgent: string
  ): Promise<void> {
    // Get memberships
    const membershipDoc = await db
      .collection("memberships")
      .where("userId", "==", targetUserId)
      .where("barbershopId", "==", barbershopId)
      .limit(1)
      .get();

    if (membershipDoc.empty) {
      throw new NotFoundError("Membership");
    }

    const membership = membershipDoc.docs[0];
    const membershipData = membership.data() as Membership;

    // Check if remover can remove target
    if (!canRemoveMember(removerRole, membershipData.role)) {
      throw new AuthorizationError("Cannot suspend this user");
    }

    const batch = db.batch();

    // Suspend membership
    batch.update(membership.ref, {
      isActive: false,
      suspendedAt: new Date(),
      suspendedReason: reason,
      updatedAt: new Date(),
    });

    // Invalidate all sessions for this user in this barbershop
    const sessions = await db
      .collection("sessions")
      .where("userId", "==", targetUserId)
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
      userId: removerUserId,
      barbershopId,
      action: "USER_SUSPENDED",
      resourceType: "MEMBERSHIP",
      resourceId: membership.id,
      oldValues: { isActive: true },
      newValues: {
        isActive: false,
        reason,
      },
      ipAddress,
      userAgent,
      result: "SUCCESS",
      errorMessage: null,
      timestamp: new Date(),
      severity: "CRITICAL",
    });

    await batch.commit();
  }

  /**
   * Update member role and permissions
   */
  static async updateMemberRole(
    barbershopId: string,
    targetUserId: string,
    newRole: Role,
    newPermissions: Permission[],
    updaterUserId: string,
    updaterRole: Role,
    ipAddress: string,
    userAgent: string
  ): Promise<Membership> {
    // Get membership
    const membershipDoc = await db
      .collection("memberships")
      .where("userId", "==", targetUserId)
      .where("barbershopId", "==", barbershopId)
      .limit(1)
      .get();

    if (membershipDoc.empty) {
      throw new NotFoundError("Membership");
    }

    const membership = membershipDoc.docs[0];
    const oldMembership = membership.data() as Membership;

    // Check if updater can delegate new role
    if (!canDelegatePermission(updaterRole, newRole, "assign_roles" as Permission)) {
      throw new AuthorizationError("Cannot assign this role");
    }

    // Validate permissions
    const defaultPermissions = ROLE_DEFAULT_PERMISSIONS[newRole];
    const finalPermissions = newPermissions || defaultPermissions;

    for (const permission of finalPermissions) {
      if (!defaultPermissions.includes(permission)) {
        throw new AuthorizationError(
          `Cannot assign ${permission} to ${newRole} role`
        );
      }
    }

    // Update membership
    const updateData = {
      role: newRole,
      permissions: finalPermissions,
      updatedAt: new Date(),
    };

    await membership.ref.update(updateData);

    // Create audit log
    await db.collection("auditLog").add({
      userId: updaterUserId,
      barbershopId,
      action: "ROLE_CHANGED",
      resourceType: "MEMBERSHIP",
      resourceId: membership.id,
      oldValues: {
        role: oldMembership.role,
        permissions: oldMembership.permissions,
      },
      newValues: {
        role: newRole,
        permissions: finalPermissions,
      },
      ipAddress,
      userAgent,
      result: "SUCCESS",
      errorMessage: null,
      timestamp: new Date(),
      severity: "CRITICAL",
    });

    const updatedDoc = await membership.ref.get();
    return updatedDoc.data() as Membership;
  }
}
