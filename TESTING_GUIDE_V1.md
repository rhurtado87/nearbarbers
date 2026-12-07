# NearBarbers Business Security V1 - Testing & Validation Guide

**Date:** December 6, 2026  
**Version:** 1.0  
**Purpose:** Comprehensive testing protocol for Security V1 delivery

---

## 🧪 TEST CATEGORIES

### 1. Security Tests (Critical)
### 2. Functional Tests (Core Features)
### 3. Integration Tests (System Flow)
### 4. Database Tests (Data Integrity)
### 5. API Tests (Endpoint Validation)
### 6. Performance Tests (Scalability)

---

## 🔐 SECURITY TESTS

### Test 1: Data Isolation - Cross-Barbershop Access Prevention

**Objective:** Ensure users cannot access another barbershop's data

**Setup:**
1. Create Barbershop A (Owner: User1)
2. Create Barbershop B (Owner: User2)
3. Add User3 to Barbershop A as BARBER
4. User3 should have access to Barbershop A, NOT Barbershop B

**Test Cases:**

```
SC-1.1: User without membership cannot access barbershop
├─ User3 attempts GET /api/barbershops/barb_B_id
├─ Expected: 403 Forbidden
└─ Actual: [TO BE TESTED]

SC-1.2: Firestore rules block direct read
├─ User3 attempts firestore read from barbershops/barb_B_id
├─ Expected: Permission denied
└─ Actual: [TO BE TESTED]

SC-1.3: User cannot query other barbershop's memberships
├─ User3 queries memberships where barbershopId == barb_B_id
├─ Expected: Empty result set (no documents returned)
└─ Actual: [TO BE TESTED]

SC-1.4: User cannot access other barbershop's audit log
├─ User3 attempts GET /api/barbershops/barb_B_id/audit-log
├─ Expected: 403 Forbidden
└─ Actual: [TO BE TESTED]

SC-1.5: Suspended user loses access immediately
├─ User3 is BARBER in Barbershop A
├─ Owner suspends User3
├─ User3 attempts GET /api/barbershops/barb_A_id
├─ Expected: 403 Forbidden "Account suspended"
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 5 tests pass
- [ ] No data leakage between barbershops
- [ ] Suspension removes access immediately
- [ ] Firestore rules cannot be bypassed

---

### Test 2: Permission Enforcement

**Objective:** Verify role-based permissions are enforced

**Setup:**
1. Create barbershop with Owner, Manager, Barber
2. Test each role's allowed/denied operations

**Test Cases:**

```
SC-2.1: BARBER cannot invite staff
├─ Barber attempts POST /api/barbershops/{id}/members/invite
├─ Expected: 403 Forbidden "Missing permission: invite_staff"
└─ Actual: [TO BE TESTED]

SC-2.2: MANAGER cannot change OWNER role
├─ Manager attempts to promote Barber to Manager role
├─ Expected: 403 Forbidden "Cannot assign this role"
└─ Actual: [TO BE TESTED]

SC-2.3: MANAGER can suspend BARBER
├─ Manager attempts suspend BARBER
├─ Expected: 200 Success
└─ Actual: [TO BE TESTED]

SC-2.4: ASSISTANT cannot suspend anyone
├─ Assistant attempts suspend BARBER
├─ Expected: 403 Forbidden
└─ Actual: [TO BE TESTED]

SC-2.5: OWNER can perform all operations
├─ Owner attempts invite, suspend, role change
├─ Expected: All succeed
└─ Actual: [TO BE TESTED]

SC-2.6: Permission check happens server-side
├─ Client modifies permission list locally
├─ Client sends modified token
├─ Expected: Server revalidates from DB, operation fails
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 6 tests pass
- [ ] Server validates permissions regardless of client
- [ ] Role hierarchy enforced
- [ ] Permissions immutable from client

---

### Test 3: User Suspension Impact

**Objective:** Verify suspension invalidates all access

**Setup:**
1. Create user with active session in multiple barbershops
2. Suspend user
3. Verify all sessions revoked

**Test Cases:**

```
SC-3.1: Suspension invalidates current session
├─ User has active session token
├─ User suspended by Owner
├─ User attempts GET /api/auth/me with token
├─ Expected: 401 Unauthorized "Token revoked"
└─ Actual: [TO BE TESTED]

SC-3.2: Suspension affects all barbershops
├─ User member in Barbershop A and B
├─ User suspended from Barbershop A
├─ Expected: User loses access to Barbershop A only
├─ Expected: User retains access to Barbershop B
└─ Actual: [TO BE TESTED]

SC-3.3: Reactivation restores access
├─ User suspended
├─ Owner reactivates user
├─ User can login again
├─ Expected: User regains access
└─ Actual: [TO BE TESTED]

SC-3.4: Audit log shows suspension
├─ User suspended with reason "Policy violation"
├─ Check auditLog collection
├─ Expected: Entry with action=USER_SUSPENDED, severity=CRITICAL
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 4 tests pass
- [ ] Suspension immediate
- [ ] Sessions revoked
- [ ] Reactivation works
- [ ] Audit trail complete

---

### Test 4: Invitation Security

**Objective:** Verify invitation tokens are secure

**Setup:**
1. Create invitation
2. Test token security

**Test Cases:**

```
SC-4.1: Token is single-use
├─ Invitation created with token
├─ User1 accepts with token
├─ User2 attempts to accept with same token
├─ Expected: 400 Invalid token / already used
└─ Actual: [TO BE TESTED]

SC-4.2: Expired invitation cannot be accepted
├─ Invitation created
├─ Wait 7 days (or simulate)
├─ User attempts to accept
├─ Expected: 400 Invitation expired
└─ Actual: [TO BE TESTED]

SC-4.3: Token is hashed in database
├─ Create invitation
├─ Check invitations collection in Firestore
├─ Expected: Token field contains hash, not plain text
└─ Actual: [TO BE TESTED]

SC-4.4: Invitation matches email domain
├─ Invitation for user@example.com
├─ Different user (user2@example.com) attempts to accept
├─ Expected: 403 Forbidden "Email mismatch"
└─ Actual: [TO BE TESTED]

SC-4.5: Revoked invitation cannot be accepted
├─ Invitation created
├─ Owner revokes invitation
├─ User attempts to accept
├─ Expected: 400 Invitation revoked
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 5 tests pass
- [ ] Tokens secure and hashed
- [ ] Email verification works
- [ ] Expiration enforced
- [ ] Revocation works

---

## ✅ FUNCTIONAL TESTS

### Test 5: User Registration

**Objective:** Verify complete user registration flow

**Test Cases:**

```
FT-5.1: Valid registration creates user
├─ POST /api/auth/register
├─ Email: test@example.com
├─ Password: ValidPass123!
├─ Full Name: John Doe
├─ Phone: +1234567890
├─ Expected: 201 Created, authToken returned, user created in Firestore
└─ Actual: [TO BE TESTED]

FT-5.2: Duplicate email rejected
├─ Register user1@example.com
├─ Attempt register user1@example.com again
├─ Expected: 409 Conflict "Email already registered"
└─ Actual: [TO BE TESTED]

FT-5.3: Invalid password rejected
├─ Attempt register with password: "weak"
├─ Expected: 400 Validation error with requirements
└─ Actual: [TO BE TESTED]

FT-5.4: Invalid email rejected
├─ Attempt register with email: "invalid-email"
├─ Expected: 400 Invalid email format
└─ Actual: [TO BE TESTED]

FT-5.5: Short name rejected
├─ Attempt register with name: "J"
├─ Expected: 400 Name too short
└─ Actual: [TO BE TESTED]

FT-5.6: Audit log created
├─ Register user
├─ Check auditLog collection
├─ Expected: Entry with action=USER_REGISTERED
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 6 tests pass
- [ ] User document created in Firestore
- [ ] Firebase Auth user created
- [ ] Email verification initiated
- [ ] Audit trail recorded

---

### Test 6: Barbershop Creation

**Objective:** Verify barbershop creation and OWNER role setup

**Test Cases:**

```
FT-6.1: Valid barbershop creation
├─ POST /api/barbershops
├─ Body: name, email, address, city, timezone, etc.
├─ Expected: 201 Created, barbershopId returned
└─ Actual: [TO BE TESTED]

FT-6.2: Creator becomes OWNER
├─ Create barbershop
├─ Check memberships collection
├─ Expected: Entry with userId=creator, role=OWNER, permissions=ALL
└─ Actual: [TO BE TESTED]

FT-6.3: Barbershop appears in user's list
├─ Create barbershop
├─ Call GET /api/barbershops
├─ Expected: New barbershop in list
└─ Actual: [TO BE TESTED]

FT-6.4: Invalid country code rejected
├─ POST /api/barbershops with countryCode="XX"
├─ Expected: 400 Invalid country code
└─ Actual: [TO BE TESTED]

FT-6.5: Audit log created
├─ Create barbershop
├─ Check auditLog
├─ Expected: Entry with action=BARBERSHOP_CREATED, severity=CRITICAL
└─ Actual: [TO BE TESTED]

FT-6.6: Barbershop settings initialized
├─ Create barbershop
├─ Check barbershop document
├─ Expected: settings.currency, settings.language, settings.invoicePrefix
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 6 tests pass
- [ ] OWNER membership auto-created
- [ ] All permissions assigned
- [ ] Audit logged as CRITICAL
- [ ] Settings initialized

---

### Test 7: Staff Invitation

**Objective:** Verify employee invitation workflow

**Test Cases:**

```
FT-7.1: Valid invitation creates record
├─ POST /api/barbershops/{id}/members/invite
├─ Email: manager@example.com
├─ Role: MANAGER
├─ Expected: 201 Created, invitation ID and token returned
└─ Actual: [TO BE TESTED]

FT-7.2: Invitation email sent (simulate)
├─ Create invitation
├─ Expected: Email sent to invitee with token link
└─ Actual: [TO BE TESTED]

FT-7.3: Invalid role rejected
├─ Attempt invite with role="SUPERUSER"
├─ Expected: 400 Invalid role
└─ Actual: [TO BE TESTED]

FT-7.4: Duplicate email prevented
├─ Invite manager@example.com to barbershop
├─ Attempt invite same email to same barbershop
├─ Expected: 409 User already has membership
└─ Actual: [TO BE TESTED]

FT-7.5: Invite acceptance creates membership
├─ Create invitation with token
├─ POST /api/invitations/{id}/accept with token
├─ Expected: 200 Success, membership created
└─ Actual: [TO BE TESTED]

FT-7.6: Accepted user can access barbershop
├─ Accept invitation
├─ Call GET /api/barbershops/{id}
├─ Expected: 200 Success, barbershop data returned
└─ Actual: [TO BE TESTED]

FT-7.7: Audit logs invitation and acceptance
├─ Create invitation
├─ Accept invitation
├─ Check auditLog
├─ Expected: 2 entries: EMPLOYEE_INVITED, INVITATION_ACCEPTED
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 7 tests pass
- [ ] Invitation tokens secure
- [ ] Email integration working
- [ ] Membership created on acceptance
- [ ] User immediately gains access
- [ ] Audit trail complete

---

## 🔗 INTEGRATION TESTS

### Test 8: Multi-Barbershop User Flow

**Objective:** Verify user can manage multiple barbershops

**Test Cases:**

```
IT-8.1: User can create multiple barbershops
├─ User creates Barbershop A
├─ User creates Barbershop B
├─ GET /api/barbershops
├─ Expected: Both barbershops in list
└─ Actual: [TO BE TESTED]

IT-8.2: User can be invited to other barbershops
├─ User1 creates Barbershop A, invites User2
├─ User3 creates Barbershop B, invites User2
├─ User2 accepts both invitations
├─ User2 GET /api/barbershops
├─ Expected: Both barbershops visible
└─ Actual: [TO BE TESTED]

IT-8.3: User can switch active barbershop
├─ User in multiple barbershops
├─ Call GET /api/barbershops/{id} with different X-Barbershop-ID
├─ Expected: User can access any barbershop they belong to
└─ Actual: [TO BE TESTED]

IT-8.4: Roles independent per barbershop
├─ User is OWNER in Barbershop A
├─ User is BARBER in Barbershop B
├─ When accessing Barbershop A: has all permissions
├─ When accessing Barbershop B: has limited permissions
├─ Expected: Role respected per barbershop
└─ Actual: [TO BE TESTED]

IT-8.5: Suspension in one barbershop doesn't affect others
├─ User in Barbershop A and B
├─ Owner of A suspends User
├─ User cannot access A
├─ User can still access B
├─ Expected: Isolation of suspension
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 5 tests pass
- [ ] Multi-barbershop fully supported
- [ ] Role isolation working
- [ ] Suspension isolated to one barbershop
- [ ] User experience seamless

---

### Test 9: Complete Workflow

**Objective:** End-to-end realistic scenario

**Scenario:**
1. User registers
2. User creates barbershop
3. User invites manager
4. Manager accepts invitation
5. Manager invites barber
6. Barber accepts invitation
7. Verify permissions at each level
8. Suspend barber
9. Verify suspension

**Expected Result:** All steps complete successfully ✅

---

## 🗄️ DATABASE TESTS

### Test 10: Data Integrity

**Objective:** Verify database consistency

**Test Cases:**

```
DB-10.1: User document structure
├─ Create user via API
├─ Verify Firestore document has all required fields
├─ Expected: uid, email, fullName, phone, createdAt, etc.
└─ Actual: [TO BE TESTED]

DB-10.2: Barbershop document structure
├─ Create barbershop
├─ Verify document has all fields
├─ Expected: id, name, ownerUserId, settings, createdAt, etc.
└─ Actual: [TO BE TESTED]

DB-10.3: Membership document structure
├─ Create membership
├─ Verify document has all fields
├─ Expected: userId, barbershopId, role, permissions, isActive, etc.
└─ Actual: [TO BE TESTED]

DB-10.4: Audit log structure
├─ Trigger action
├─ Verify audit entry
├─ Expected: userId, barbershopId, action, oldValues, newValues, timestamp
└─ Actual: [TO BE TESTED]

DB-10.5: Timestamps in UTC
├─ Create documents
├─ Check timestamps
├─ Expected: All timestamps in ISO 8601 format, UTC timezone
└─ Actual: [TO BE TESTED]

DB-10.6: No null/undefined critical fields
├─ Create multiple entities
├─ Scan database for null values in critical fields
├─ Expected: No nulls in: id, userId, barbershopId, role, permissions
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 6 tests pass
- [ ] Schema consistent
- [ ] No data corruption
- [ ] Timestamps correct
- [ ] Database integrity maintained

---

## 🔌 API TESTS

### Test 11: HTTP Status Codes

**Objective:** Verify correct status codes returned

**Test Cases:**

```
API-11.1: 200 Success responses
├─ GET /api/auth/me (valid token)
├─ GET /api/barbershops
├─ Expected: All return 200
└─ Actual: [TO BE TESTED]

API-11.2: 201 Created responses
├─ POST /api/auth/register
├─ POST /api/barbershops
├─ POST /api/barbershops/{id}/members/invite
├─ Expected: All return 201
└─ Actual: [TO BE TESTED]

API-11.3: 400 Bad Request
├─ POST /api/auth/register with invalid email
├─ POST /api/barbershops with missing fields
├─ Expected: Both return 400
└─ Actual: [TO BE TESTED]

API-11.4: 401 Unauthorized
├─ GET /api/auth/me (no token)
├─ POST /api/barbershops (expired token)
├─ Expected: Both return 401
└─ Actual: [TO BE TESTED]

API-11.5: 403 Forbidden
├─ GET /api/barbershops (no membership)
├─ POST /api/barbershops/{id}/members/invite (no permission)
├─ Expected: Both return 403
└─ Actual: [TO BE TESTED]

API-11.6: 404 Not Found
├─ GET /api/barbershops/nonexistent_id
├─ Expected: 404
└─ Actual: [TO BE TESTED]

API-11.7: 409 Conflict
├─ POST /api/auth/register (duplicate email)
├─ Expected: 409
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 7 tests pass
- [ ] Status codes consistent with REST standards
- [ ] Error messages helpful

---

### Test 12: Response Format Consistency

**Objective:** Verify all responses follow standard format

**Test Cases:**

```
API-12.1: Success response format
├─ Call any successful endpoint
├─ Expected: { success: true, message, data }
└─ Actual: [TO BE TESTED]

API-12.2: Error response format
├─ Call endpoint with error condition
├─ Expected: { success: false, error: { code, message, details } }
└─ Actual: [TO BE TESTED]

API-12.3: Consistent error codes
├─ Test various error conditions
├─ Expected: Error codes like AUTHENTICATION_ERROR, AUTHORIZATION_ERROR, etc.
└─ Actual: [TO BE TESTED]

API-12.4: No sensitive data in errors
├─ Trigger various errors
├─ Check responses for passwords, tokens, etc.
├─ Expected: No sensitive data exposed
└─ Actual: [TO BE TESTED]
```

**Verification:**
- [ ] All 4 tests pass
- [ ] Response format consistent
- [ ] No data leakage in errors

---

## ⚡ PERFORMANCE TESTS

### Test 13: Response Times

**Objective:** Verify acceptable performance

**Test Cases:**

```
PERF-13.1: Register endpoint
├─ POST /api/auth/register
├─ Expected: < 2 seconds
└─ Actual: [TO BE TESTED] ___ ms

PERF-13.2: Barbershop creation
├─ POST /api/barbershops
├─ Expected: < 1.5 seconds
└─ Actual: [TO BE TESTED] ___ ms

PERF-13.3: List barbershops
├─ GET /api/barbershops (user with 10 barbershops)
├─ Expected: < 500 ms
└─ Actual: [TO BE TESTED] ___ ms

PERF-13.4: Get barbershop details
├─ GET /api/barbershops/{id}
├─ Expected: < 500 ms
└─ Actual: [TO BE TESTED] ___ ms

PERF-13.5: Invite employee
├─ POST /api/barbershops/{id}/members/invite
├─ Expected: < 1 second
└─ Actual: [TO BE TESTED] ___ ms

PERF-13.6: Accept invitation
├─ POST /api/invitations/{id}/accept
├─ Expected: < 1.5 seconds
└─ Actual: [TO BE TESTED] ___ ms
```

**Verification:**
- [ ] All endpoints within SLA
- [ ] Database queries optimized
- [ ] No timeout issues
- [ ] Scalable architecture

---

## 📊 TEST SUMMARY TEMPLATE

```
NearBarbers Security V1 - Test Results
======================================

Date: ___________
Tester: ___________
Environment: ___________

SECURITY TESTS
✓ Data Isolation: __/5 passed
✓ Permission Enforcement: __/6 passed
✓ User Suspension: __/4 passed
✓ Invitation Security: __/5 passed
✓ Total: __/20 (Target: 20/20)

FUNCTIONAL TESTS
✓ User Registration: __/6 passed
✓ Barbershop Creation: __/6 passed
✓ Staff Invitation: __/7 passed
✓ Total: __/19 (Target: 19/19)

INTEGRATION TESTS
✓ Multi-Barbershop: __/5 passed
✓ Complete Workflow: __/9 steps completed
✓ Total: __/14 (Target: 14/14)

DATABASE TESTS
✓ Data Integrity: __/6 passed
✓ Total: __/6 (Target: 6/6)

API TESTS
✓ HTTP Status Codes: __/7 passed
✓ Response Format: __/4 passed
✓ Total: __/11 (Target: 11/11)

PERFORMANCE TESTS
✓ Response Times: __/6 passed
✓ Total: __/6 (Target: 6/6)

═══════════════════════════════════════════
OVERALL: __/76 tests passed
SUCCESS RATE: __% (Target: 100%)

ISSUES FOUND:
1. [List any failures]
2. [List any issues]
3. [List recommendations]

SIGN-OFF: ___________
DATE: ___________
```

---

## ✅ ACCEPTANCE CRITERIA

Before launching V1, verify:

- [ ] All 76 tests pass
- [ ] Zero security vulnerabilities found
- [ ] Zero data leakage incidents
- [ ] 100% audit trail coverage
- [ ] Response times within SLA
- [ ] No critical bugs
- [ ] Documentation complete
- [ ] Team trained
- [ ] Deployment guide followed
- [ ] Rollback plan in place

---

## 🚀 GO/NO-GO DECISION TEMPLATE

```
GO DECISION CHECKLIST
════════════════════════════════════════════

Security & Privacy:
  [ ] All security tests passed
  [ ] Data isolation verified at all layers
  [ ] Audit logging working
  [ ] User suspension effective
  
Functionality:
  [ ] All features working end-to-end
  [ ] Multi-barbershop fully supported
  [ ] Role system enforced
  [ ] Permissions applied correctly
  
Quality:
  [ ] No critical bugs
  [ ] No critical security issues
  [ ] Performance acceptable
  [ ] Database integrity verified
  
Operations:
  [ ] Deployment successful
  [ ] Firestore indexes created
  [ ] Security rules deployed
  [ ] Monitoring configured
  [ ] Team trained
  
Documentation:
  [ ] API documentation complete
  [ ] Deployment guide followed
  [ ] Testing results documented
  [ ] Runbook prepared
  
════════════════════════════════════════════

DECISION: [ ] GO  [ ] NO-GO

Signed: ____________  Date: ____________
```

---

**Testing Document Version:** 1.0  
**Status:** Ready for QA  
**Date:** December 6, 2026
