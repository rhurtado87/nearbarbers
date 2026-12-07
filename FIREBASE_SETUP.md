# Instructions for google-services.json

## Where to Get google-services.json

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Create a new project called "NearBarbers"
3. Add an Android app with:
   - Package name: `com.nearbarbers.app`
   - App name: `NearBarbers`
   - Debug signing certificate SHA-1: (Get from Android Studio or `./gradlew signingReport`)
4. Click "Download google-services.json"
5. Move the file to `app/google-services.json`

## Important Notes

- **DO NOT** commit google-services.json to version control
- Add it to .gitignore
- Each team member should have their own copy
- Production and development may need separate Firebase projects

## Alternative: Android Studio Auto-Setup

1. In Android Studio: Tools → Firebase
2. Select "Authentication"
3. Click "Get Started"
4. Follow the wizard to connect Firebase
5. This will automatically create and download google-services.json

## After Placement

Once you have the file in place:
```bash
./gradlew clean build
```

This will compile the Firebase configuration into your app.

## Academy NB content

The Academy screen reads published documents from `academyContent` in Firestore.
The rules in `firestore.rules` require sign-in for published content and restrict
editing to the configured administrator. Deploy the rules to the intended Firebase
project before relying on them.

Each document must follow the `academyContent` schema in `firestore.rules`.
Set `type` to `SCHOOL`, `COURSE`, or `EVENT`, `published` to `true`, and `order`
to an integer. The screen displays the title, description, provider, location,
and date; `actionUrl` may be empty or a valid HTTPS URL. Unpublished items are
not shown. An empty screen means there are no published items in the selected
category; connection or permission errors offer a retry.
Set `imageUrl` to an HTTPS image URL or an empty string to use a category icon.

## Client and barber messages

The Messages card and menu open a Firestore-backed inbox. A client starts a
conversation from an existing `barbers/{uid}` profile; the corresponding
`users/{uid}` document must have role `BARBER`. The client account must have
role `CLIENT` and a `fullName`. Profiles are not created automatically. The
directory now reads existing Firestore barber profiles instead of sample
barbers. The profile editor remains a prototype; the directory does not publish
availability.

The `messaging` callable creates conversations, sends messages, and marks them
read. Its transactions update `directChats` and its `messages` subcollection;
clients can read only conversations they participate in and cannot write these
documents directly. Opening a conversation clears its unread indicator only
after the latest message has been received. Existing `conversations` documents
are not migrated. This feature does not send push notifications.

The Android build alone does not deploy Firebase changes. Before using messages,
review and deploy both the `messaging` function and the complete `firestore.rules`
to the intended Firebase project. The existing root `firebase.json` is not a standard deploy configuration;
`firebase.deploy.json` specifies the functions source and rules. Select the
correct project explicitly and build the functions before deploying. Deploying
rules replaces the project's current rules;
review the entire file before deployment. Cloud Functions deployment may
require an appropriate Firebase billing plan. Do not treat the Admin SDK or
console as constrained by Firestore client rules.

Local checks use a demo project and do not deploy anything:

```powershell
cd functions
npm.cmd test
cd ..
firebase emulators:exec --only firestore --project demo-nearbarbers --config firebase.messaging-emulator.json "node --test functions\emulator-tests"
```

The emulator tests check participant reads, rejected client writes, callable
authorization, real Firestore transactions, and the unread race. They do not
replace a two-account end-to-end test against the intended deployment.

## Barber verification and appointments

Barbers choose a California barber license, New York barber license, or Mexico
CONOCER certificate and submit its number and an insurance declaration for
administrator review. The administrator screen links to the relevant official
lookup site without sending the submitted number automatically. A CONOCER
certificate is not automatically equivalent to a license; verify identity and
local requirements separately. The New York dataset includes only active
licenses and can be delayed, so a missing result is not proof of invalidity.
The configured verified administrator can approve, reject, or revoke a
review. Review is manual; the system does not independently validate credentials
or insurance. Re-submission resets approval and disables previously published
availability. Verification records are readable only by the barber and the
configured administrator. Administrative changes and appointment decisions
are recorded in server-written audit collections.

New submissions require `credentialType` (`CA_BARBER_LICENSE`,
`NY_BARBER_LICENSE`, or `MX_CONOCER_CERTIFICATE`). Existing records without
this field remain readable and are shown as unspecified; they must not be
assumed to belong to a jurisdiction. Older app versions cannot submit requests
after the updated callable is deployed, so distribute the updated app alongside
the function. No rules change is needed for this field.

The appointment screen reads `appointments` documents where `barberId` is the
signed-in barber's Firebase UID. Each new document must contain `barberId` and
`userId` (Firebase UIDs), `clientName` and `serviceName` (nonempty strings),
`startsAt` (Firestore timestamp), and `status` (`PENDING`, `APPROVED`,
`DECLINED`, `CANCELLED`, or `COMPLETED`). Times are displayed in the device's
local time zone. The `manageAppointmentStatus` callable allows the assigned
barber to decline pending appointments and requires an approved verification to
approve one. Client writes to appointments and verification records are denied.
The existing booking flow does **not** create these documents, and no payment
integration was added. Existing availability UI remains disabled pending its
real server integration.

Before deploying, inspect existing barber records: old `isAvailable` values are
not automatically migrated or reset merely by deploying rules. Deploy the new
callables (`manageBarberVerification`, `manageAppointmentStatus`, `messaging`)
and the complete rules together to the correct project. Test with separate
barber, client, administrator, and unauthorized accounts; never rely solely on
the app UI for access control. Firebase Admin SDK and console operations bypass
client rules.

After review, use an explicitly selected project:

```powershell
cd functions
npm.cmd run build
cd ..
firebase.cmd deploy --config firebase.deploy.json --project YOUR_PROJECT_ID --only functions:messaging,functions:manageBarberVerification,functions:manageAppointmentStatus,firestore:rules
```
