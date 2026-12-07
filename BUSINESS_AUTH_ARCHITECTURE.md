# NearBarbers Business - Authentication & Authorization Architecture

**Status:** Design Phase
**Priority:** Critical
**Module:** NearBarbers Business
**Integration:** Main NearBarbers App

---

## 1. SYSTEM OVERVIEW

### 1.1 Core Principles

```
┌─────────────────────────────────────────────────────────────────┐
│                   NearBarbers Business Ecosystem                 │
├─────────────────────────────────────────────────────────────────┤
│                                                                   │
│  ┌──────────────┐    ┌──────────────┐    ┌──────────────┐       │
│  │  Barbershop  │    │  Barbershop  │    │  Barbershop  │       │
│  │      A       │    │      B       │    │      C       │       │
│  └──────┬───────┘    └──────┬───────┘    └──────┬───────┘       │
│         │                    │                    │               │
│         └────────────────────┼────────────────────┘               │
│                              │                                     │
│                    ┌─────────▼──────────┐                        │
│                    │  Unified User Pool  │                       │
│                    │  (Firebase Auth)    │                       │
│                    └────────────────────┘                        │
│                                                                   │
│  User can belong to multiple barbershops with                   │
│  independent roles, permissions, and data access               │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘
```

### 1.2 Non-Negotiable Rules

1. ✅ No user can access data without active membership
2. ✅ Never trust client-side permissions exclusively
3. ✅ Every operation validates: identity → barbershop → role → permission
4. ✅ Platform admin has NO automatic business access
5. ✅ Confirmed transactions preserve history (immutable)
6. ✅ Important changes are audited
7. ✅ User suspension invalidates active sessions
8. ✅ Protection works at API and database level

---

## 2. DATABASE SCHEMA

### 2.1 Collections Structure

```
users/
  ├── {userId}
  │   ├── email: string
  │   ├── fullName: string
  │   ├── phone: string
  │   ├── profileImage: string
  │   ├── isActive: boolean
  │   ├── createdAt: timestamp
  │   ├── updatedAt: timestamp
  │   ├── lastLogin: timestamp
  │   └── preferredBarbershopId: string (reference)

barbershops/
  ├── {barbershopId}
  │   ├── name: string
  │   ├── ownerUserId: string (reference)
  │   ├── email: string
  │   ├── phone: string
  │   ├── address: string
  │   ├── city: string
  │   ├── region: string
  │   ├── postalCode: string
  │   ├── countryCode: string
  │   ├── timezone: string
  │   ├── logo: string
  │   ├── isActive: boolean
  │   ├── createdAt: timestamp
  │   ├── updatedAt: timestamp
  │   └── settings: map
  │       ├── currency: string
  │       ├── language: string
  │       └── businessHours: map

memberships/
  ├── {memberId}
  │   ├── userId: string (reference)
  │   ├── barbershopId: string (reference)
  │   ├── role: enum [OWNER, MANAGER, BARBER, ASSISTANT]
  │   ├── permissions: array<string>
  │   ├── isActive: boolean
  │   ├── invitedAt: timestamp
  │   ├── acceptedAt: timestamp
  │   ├── invitedBy: string (userId reference)
  │   ├── suspendedAt: timestamp
  │   ├── suspendedReason: string
  │   ├── createdAt: timestamp
  │   └── updatedAt: timestamp

invitations/
  ├── {invitationId}
  │   ├── barbershopId: string (reference)
  │   ├── email: string
  │   ├── role: enum
  │   ├── permissions: array<string>
  │   ├── invitedBy: string (userId reference)
  │   ├── status: enum [PENDING, ACCEPTED, EXPIRED, REVOKED]
  │   ├── expiresAt: timestamp
  │   ├── acceptedAt: timestamp
  │   ├── acceptedByUserId: string (reference)
  │   ├── createdAt: timestamp
  │   └── token: string (hashed)

rolePermissions/
  ├── {roleId}
  │   ├── role: enum [OWNER, MANAGER, BARBER, ASSISTANT]
  │   ├── defaultPermissions: array<string>
  │   ├── canDelegate: array<string>
  │   ├── description: string
  │   └── createdAt: timestamp

auditLog/
  ├── {auditId}
  │   ├── userId: string (reference)
  │   ├── barbershopId: string (reference)
  │   ├── action: string
  │   ├── resourceType: string
  │   ├── resourceId: string
  │   ├── oldValues: map
  │   ├── newValues: map
  │   ├── ipAddress: string
  │   ├── userAgent: string
  │   ├── result: enum [SUCCESS, FAILED]
  │   ├── errorMessage: string
  │   ├── timestamp: timestamp
  │   └── severity: enum [INFO, WARNING, CRITICAL]

sessions/
  ├── {sessionId}
  │   ├── userId: string (reference)
  │   ├── barbershopId: string (reference)
  │   ├── authToken: string (hashed)
  │   ├── refreshToken: string (hashed)
  │   ├── isActive: boolean
  │   ├── ipAddress: string
  │   ├── userAgent: string
  │   ├── createdAt: timestamp
  │   ├── expiresAt: timestamp
  │   ├── lastActivityAt: timestamp
  │   └── revokedAt: timestamp
```

### 2.2 Firestore Indexes

Required compound indexes:
- `memberships`: (barbershopId, isActive, userId)
- `memberships`: (userId, isActive, barbershopId)
- `auditLog`: (barbershopId, timestamp DESC)
- `auditLog`: (userId, timestamp DESC)
- `sessions`: (userId, isActive, expiresAt)

---

## 3. AUTHENTICATION FLOW

### 3.1 User Registration

```
Client: Register Request (email, password, fullName)
         ↓
Server: Validate input
         ↓
Server: Create Firebase Auth User
         ↓
Server: Create User Document
         {
           userId, email, fullName, phone, 
           createdAt, isActive=true,
           preferredBarbershopId=null
         }
         ↓
Server: Audit Log Entry
         {
           action="USER_REGISTERED",
           userId, timestamp
         }
         ↓
Client: Return success + setup barbershop/join prompt
```

### 3.2 Barbershop Registration

```
Client: Register Barbershop (name, email, address, etc.)
         ↓
Server: Validate user is authenticated & email verified
         ↓
Server: Create Barbershop Document
         {
           barbershopId, ownerUserId, name, email,
           phone, address, createdAt, isActive=true,
           settings: {...}
         }
         ↓
Server: Create OWNER Membership
         {
           userId, barbershopId, role=OWNER,
           permissions=[ALL], acceptedAt=NOW,
           isActive=true
         }
         ↓
Server: Audit Log Entry
         {
           action="BARBERSHOP_CREATED",
           userId, barbershopId
         }
         ↓
Client: Return barbershopId + redirect to dashboard
```

### 3.3 Login Flow

```
Client: Login Request (email, password)
         ↓
Server: Authenticate with Firebase
         ↓
Server: Fetch User Document
         ↓
Server: Validate isActive == true
         ↓
Server: Fetch All Active Memberships
         {
           where: userId, isActive=true
         }
         ↓
Server: Create Session Document
         {
           sessionId, userId, selectedBarbershopId,
           authToken (hashed), refreshToken (hashed),
           isActive=true, expiresAt=NOW+30d,
           ipAddress, userAgent
         }
         ↓
Server: Audit Log Entry
         {
           action="LOGIN_SUCCESS",
           userId, barbershopId,
           ipAddress, userAgent
         }
         ↓
Client: Return {authToken, refreshToken, memberships[], selectedBarbershop}
```

---

## 4. AUTHORIZATION MODEL

### 4.1 Role Hierarchy

```
OWNER
  └─ Full system access within barbershop
     - Can manage all employees
     - Can configure all settings
     - Can access all financial data
     - Can assign/revoke roles
     - Can suspend users
     - Can view audit logs

MANAGER
  └─ Administrative access (delegated)
     - Can manage BARBER & ASSISTANT roles
     - Can configure selected settings
     - Can access financial dashboards
     - Cannot create/delete OWNER
     - Cannot manage MANAGER roles
     - Can view audit logs

BARBER
  └─ Operational access
     - Can manage own schedule
     - Can accept/reject bookings
     - Can access own commission data
     - Can view personal audit
     - Limited settings access

ASSISTANT
  └─ Support access
     - Can view schedule
     - Can update booking status
     - Can view barbershop info
     - No financial access
     - Minimal audit access
```

### 4.2 Permission System

```
Core Permissions:
├── MANAGE_STAFF
│   ├── invite_staff
│   ├── remove_staff
│   ├── suspend_staff
│   └── assign_roles
├── MANAGE_SETTINGS
│   ├── edit_barbershop_info
│   ├── edit_hours
│   ├── manage_services
│   └── manage_pricing
├── MANAGE_BOOKINGS
│   ├── view_all_bookings
│   ├── approve_bookings
│   ├── cancel_bookings
│   └── reassign_bookings
├── MANAGE_PAYMENTS
│   ├── view_payments
│   ├── process_refunds
│   ├── generate_reports
│   └── manage_commissions
├── MANAGE_INVENTORY
│   ├── view_inventory
│   ├── add_items
│   ├── remove_items
│   └── manage_stock
├── MANAGE_FINANCES
│   ├── view_financials
│   ├── generate_reports
│   ├── manage_expenses
│   └── manage_loans
├── MANAGE_AUDIT_LOG
│   ├── view_audit_log
│   ├── export_audit_log
│   └── delete_audit_entries (OWNER only)
└── MANAGE_USERS
    ├── view_audit_log
    └── export_audit_log
```

### 4.3 Permission Validation (Server-Side)

**Every operation MUST validate:**

```pseudocode
function validateOperation(userId, barbershopId, action, resource) {
  // 1. Validate user authentication
  currentUser = getAuthenticatedUser(userId)
  if (!currentUser || !currentUser.isActive) {
    throw UNAUTHORIZED("User not authenticated or inactive")
  }

  // 2. Validate membership exists and is active
  membership = getMembership(userId, barbershopId)
  if (!membership || !membership.isActive) {
    throw FORBIDDEN("User has no active membership in barbershop")
  }

  // 3. Validate role exists
  role = membership.role
  if (!role) {
    throw FORBIDDEN("User role not found")
  }

  // 4. Validate permission
  requiredPermission = getRequiredPermission(action)
  if (!membership.permissions.includes(requiredPermission)) {
    throw FORBIDDEN("User lacks required permission: " + requiredPermission)
  }

  // 5. Validate data isolation (resource belongs to barbershop)
  if (resource.barbershopId != barbershopId) {
    throw FORBIDDEN("Resource does not belong to user's barbershop")
  }

  // 6. Log attempt
  auditLog({
    userId, barbershopId, action, result: SUCCESS
  })

  return true
}
```

---

## 5. INVITATION SYSTEM

### 5.1 Invite Employee Flow

```
Client: Request Invite (email, role, permissions)
         ↓
Server: Validate MANAGE_STAFF permission
         ↓
Server: Check if email already has membership
         if yes: return error "User already member"
         ↓
Server: Create Invitation Document
         {
           invitationId, barbershopId, email, role,
           permissions, invitedBy=currentUserId,
           status=PENDING, expiresAt=NOW+7d,
           token=(unique encrypted), createdAt
         }
         ↓
Server: Send Email Invitation
         - Link contains: barbershopId, invitationId, token
         - Expires in 7 days
         ↓
Server: Audit Log Entry
         {
           action="EMPLOYEE_INVITED",
           userId, barbershopId, invitedEmail,
           role, permissions
         }
         ↓
Client: Show "Invitation sent" confirmation
```

### 5.2 Accept Invitation Flow

```
Client: Click invitation link with token
         ↓
Server: Validate token & not expired
         ↓
Server: If user not logged in:
         - Redirect to register/login
         ↓
Server: If user logged in:
         ↓
Server: Validate token matches invitation
         ↓
Server: Create Membership Document
         {
           userId, barbershopId, role, permissions,
           isActive=true, acceptedAt=NOW,
           invitedBy=originalInviterId
         }
         ↓
Server: Update Invitation status=ACCEPTED
         acceptedByUserId=currentUserId, acceptedAt=NOW
         ↓
Server: Audit Log Entry
         {
           action="INVITATION_ACCEPTED",
           userId, barbershopId, invitedBy
         }
         ↓
Client: Add barbershop to user's membership list
         Redirect to barbershop dashboard
```

---

## 6. MULTI-BARBERSHOP SWITCHING

### 6.1 Active Barbershop Selection

```
User Structure:
{
  userId: "usr_123",
  memberships: [
    { barbershopId: "barb_A", role: "OWNER" },
    { barbershopId: "barb_B", role: "MANAGER" },
    { barbershopId: "barb_C", role: "BARBER" }
  ],
  preferredBarbershopId: "barb_A"
}

On Login:
1. Load all memberships where userId and isActive=true
2. Set preferredBarbershopId as default (or last used)
3. Display barbershop selector in app header
4. All requests use currentBarbershopId

On Switch:
1. User clicks different barbershop
2. Client: Request switch (newBarbershopId)
3. Server: Validate membership exists and isActive
4. Server: Create new session with newBarbershopId
5. Server: Update User.preferredBarbershopId
6. Server: Audit log entry
7. Client: Clear local cache, reload dashboard
```

---

## 7. DATA ISOLATION

### 7.1 Server-Side Enforcement

**Collection-level Rules (Firestore Security):**

```firestore
match /users/{userId} {
  allow read: if request.auth.uid == userId;
  allow write: if request.auth.uid == userId;
}

match /barbershops/{barbershopId} {
  allow read: if exists(/databases/$(database)/documents/memberships/$(userId)_$(barbershopId))
           && get(/databases/$(database)/documents/memberships/$(userId)_$(barbershopId)).data.isActive == true;
  allow write: if isMemberWithPermission(userId, barbershopId, "EDIT_SETTINGS");
}

match /memberships/{memberId} {
  allow read: if request.auth.uid == resource.data.userId
           || (exists(membershipDoc) && membershipDoc.data.role == "OWNER");
  allow write: if isMemberWithPermission(userId, barbershopId, "MANAGE_STAFF");
}

match /auditLog/{auditId} {
  allow read: if isMemberWithPermission(userId, resource.data.barbershopId, "VIEW_AUDIT");
  allow write: if false; // Server only
}

match /sessions/{sessionId} {
  allow read: if request.auth.uid == resource.data.userId;
  allow write: if false; // Server only
}
```

### 7.2 Backend API Validation

Every endpoint MUST:

```typescript
async function handleRequest(req: Request) {
  // 1. Extract and validate auth token
  const userId = req.headers.authorization;
  const barbershopId = req.body.barbershopId;
  
  // 2. Server-side permission check
  const hasPermission = await validatePermission(
    userId,
    barbershopId,
    requiredPermission
  );
  
  if (!hasPermission) {
    throw new ForbiddenError("Insufficient permissions");
  }
  
  // 3. Validate resource ownership
  const resource = await db.collection("resources").doc(resourceId).get();
  if (resource.data().barbershopId !== barbershopId) {
    throw new ForbiddenError("Resource not in your barbershop");
  }
  
  // 4. Proceed with operation
  // 5. Audit log
}
```

---

## 8. SESSION & SUSPENSION MANAGEMENT

### 8.1 Session Lifecycle

```
Create Session:
├─ authToken (JWT): 30 days validity
├─ refreshToken: 90 days validity
├─ Store session in DB with metadata
└─ Set in secure HTTP-only cookies

Token Refresh:
├─ Client sends refreshToken
├─ Server validates token not expired/revoked
├─ Server validates membership still active
├─ Server validates user still active
├─ Issue new authToken + refreshToken
└─ Audit log "TOKEN_REFRESHED"

Session Revocation:
├─ Set isActive = false
├─ Set revokedAt = NOW
├─ Remove/blacklist tokens
├─ Audit log "SESSION_REVOKED"
└─ Next request fails authentication
```

### 8.2 User Suspension

**When admin suspends user:**

```
1. Set membership.isActive = false
2. Set membership.suspendedAt = NOW
3. Set membership.suspendedReason = "reason"
4. Query all sessions with userId
5. For each session:
   - Set isActive = false
   - Set revokedAt = NOW
   - Add to token blacklist
6. Audit log "USER_SUSPENDED"
   - severity: CRITICAL
   - reason: included
7. Next API request fails:
   - "Account suspended. Contact support."
8. UI detects suspension and logs user out
```

**When admin reactivates user:**

```
1. Set membership.isActive = true
2. Clear suspendedAt, suspendedReason
3. Audit log "USER_REACTIVATED"
4. User can login again
5. Must recreate session with new tokens
```

---

## 9. AUDIT LOGGING

### 9.1 Audited Events

```
CRITICAL Events:
├─ USER_REGISTERED
├─ BARBERSHOP_CREATED
├─ EMPLOYEE_INVITED
├─ EMPLOYEE_ADDED
├─ ROLE_CHANGED
├─ PERMISSIONS_CHANGED
├─ USER_SUSPENDED
├─ USER_REACTIVATED
├─ LOGIN_SUCCESS
├─ LOGIN_FAILED
├─ SETTINGS_CHANGED
├─ MEMBERSHIP_REVOKED
└─ ADMIN_ACTION

INFO Events:
├─ BOOKING_CREATED
├─ BOOKING_UPDATED
├─ BOOKING_CANCELLED
├─ PAYMENT_PROCESSED
├─ INVENTORY_UPDATED
└─ SERVICE_UPDATED

Audit Entry:
{
  auditId: UUID,
  userId: string,
  barbershopId: string,
  action: string,
  resourceType: string,
  resourceId: string,
  oldValues: { ... },      // Before change
  newValues: { ... },      // After change
  ipAddress: string,
  userAgent: string,
  result: "SUCCESS" | "FAILED",
  errorMessage: string (if failed),
  timestamp: timestamp,
  severity: "INFO" | "WARNING" | "CRITICAL"
}
```

### 9.2 Immutable Audit Log

```
// Firestore Security Rules
match /auditLog/{auditId} {
  allow read: if isMemberWithPermission(userId, resource.data.barbershopId, "VIEW_AUDIT");
  allow create: if request.auth.uid != null;  // Backend only
  allow update, delete: if false;              // NEVER modify audit
  
  // Index: barbershopId, timestamp DESC
}
```

---

## 10. SECURITY BEST PRACTICES

### 10.1 API Endpoints Security Headers

```
All endpoints require:
├─ Authorization: Bearer <authToken>
├─ X-Barbershop-ID: <barbershopId>
├─ X-Client-Version: <version>
└─ User-Agent: <validated>

Response headers:
├─ Strict-Transport-Security: max-age=31536000
├─ X-Content-Type-Options: nosniff
├─ X-Frame-Options: DENY
├─ X-XSS-Protection: 1; mode=block
├─ Content-Security-Policy: default-src 'self'
└─ Cache-Control: no-store
```

### 10.2 Password Requirements

```
Minimum: 8 characters
Complexity:
  ├─ Uppercase letter (A-Z)
  ├─ Lowercase letter (a-z)
  ├─ Number (0-9)
  └─ Special character (!@#$%^&*)

Firebase handles hashing, so backend doesn't store passwords.
```

### 10.3 Email Verification

```
On Registration:
├─ Firebase sends verification email
├─ User must verify before accessing dashboard
├─ Token expires in 24 hours

On Login:
├─ Check request.auth.token.email_verified
├─ If false: prompt to verify email
├─ Restrict access to unverified users
```

### 10.4 Two-Factor Authentication (Future)

```
Planned implementation:
├─ TOTP (Time-based One-Time Password)
├─ Biometric (fingerprint/face)
├─ SMS backup codes
└─ Configuration per user
```

---

## 11. IMPLEMENTATION ROADMAP

### Phase 1: Foundation (Week 1)
- [ ] Database schema setup
- [ ] Firestore security rules
- [ ] User authentication (login/register)
- [ ] User document structure
- [ ] Session management

### Phase 2: Barbershop & Memberships (Week 2)
- [ ] Barbershop registration
- [ ] Membership system
- [ ] Role definitions
- [ ] Default permissions
- [ ] Barbershop switching

### Phase 3: Authorization (Week 2-3)
- [ ] Permission validation backend
- [ ] API endpoint guards
- [ ] Permission caching
- [ ] Dynamic permission loading

### Phase 4: Invitations (Week 3)
- [ ] Invitation creation
- [ ] Email sending
- [ ] Token validation
- [ ] Acceptance flow
- [ ] Expiration handling

### Phase 5: Audit & Security (Week 3-4)
- [ ] Audit logging system
- [ ] Session tracking
- [ ] User suspension
- [ ] Token refresh
- [ ] Security headers

### Phase 6: UI/UX (Week 4)
- [ ] Login screen
- [ ] Registration flow
- [ ] Barbershop selector
- [ ] Member management
- [ ] Settings screens

### Phase 7: Testing & Validation (Week 4-5)
- [ ] Data isolation tests
- [ ] Permission tests
- [ ] Multi-barbershop tests
- [ ] Security penetration testing
- [ ] Documentation

---

## 12. ACCEPTANCE CRITERIA

✅ **Two independent barbershops can register**
✅ **Each can invite and manage employees**
✅ **Roles function correctly**
✅ **No cross-barbershop data leakage**
✅ **Permission changes apply immediately**
✅ **Unauthorized access is rejected**
✅ **Audit trails show all actions**
✅ **Suspension invalidates sessions**
✅ **User can belong to multiple barbershops**
✅ **Platform admin has no automatic access**

---

## 13. DELIVERABLES

1. ✅ Architecture diagram (this document)
2. ⏳ Database schema & Firestore setup
3. ⏳ Authentication backend (Cloud Functions)
4. ⏳ Authorization backend (middleware)
5. ⏳ Membership system (backend)
6. ⏳ Audit logging (backend)
7. ⏳ Android UI screens
8. ⏳ Security testing suite
9. ⏳ API documentation
10. ⏳ Deployment guide

---

**Next Step:** Database schema implementation and Firestore security rules setup.
