# NearBarbers - Complete Setup Guide

## Project Overview

NearBarbers is a Kotlin-based Android application built with Jetpack Compose.
Clients can request barber appointments; in-app payment is not part of this flow.

## Architecture

The project follows **Clean Architecture + MVVM** with the following layers:

### Domain Layer (Business Logic)
- **auth/**: Authentication use cases and repositories
- **barber/**: Barber list and selection logic
- **booking/**: Appointment booking logic
- **payment/**: Payment processing logic

### Data Layer (Data Sources & Repositories)
- **auth/**: Firebase authentication data source
- **barber/**: Mock barber data source (can be replaced with Firestore)
- **booking/**: Legacy mock booking data source (not used by appointment requests)
- **payment/**: Mock payment data source (Razorpay integration)

### Presentation Layer (UI & ViewModels)
- **auth/login/**: Login screen and view model
- **barber/**: Barber list screen and view model
- **booking/**: Booking screen and view model
- **payment/**: Payment screen and view model
- **confirmation/**: Booking confirmation screen

### Core Layer
- **navigation/**: Navigation graph setup
- **theme/**: App theme, typography, and shapes
- **base/**: Base ViewModel with common state management

## Setup Instructions

### Barber and teacher access

Clients and barbers have separate accounts. A barber can additionally apply
for teacher approval from the barber dashboard. Barber work does not require
administrator verification. Teacher applications are reviewed by an
administrator; Mexico applications require a teaching-license number, while
US applications do not require a credential. Approved teachers can manage and
publish Academy classes for their approved country.
Published teacher classes link to the teacher's public barber profile when one
exists. Teachers need a public barber profile for visitors to open that link.

Deploy the updated Firestore rules and Cloud Functions together when releasing
these changes.

### Find working barbers

Barbers without a public profile are prompted to create one before turning on
their working status. Their public name, city and specialty can be edited on the
dashboard for basic profiles. Find Barbers shows only profiles marked working,
updates as status changes, and supports name, location and specialty searches.
Working status does not indicate available booking slots. The working status
remains on until the barber turns it off. Deploy the updated Firestore rules
before using this feature with Firebase.

### Editing a public barber profile

Create a public profile from the barber dashboard first. The Edit Profile
screen then saves the public name, bio, photos, portfolio, services and care
options to the same profile shown by View Public and Find Barbers. Previously
entered mock profile data is not retained after restarting the app. Public
services are used for appointment requests, including their duration and price.
Photo uploads require a configured Firebase Storage bucket and
appropriate Storage rules. Deploy the updated Firestore rules before using
the connected editor.

### Barber appointment requests

Barbers add services in Edit Profile and set repeating weekly hours and their
IANA time zone from Appointment schedule on the dashboard. The selected days
share the same hours; individual exceptions are not yet supported. Changing a
schedule does not cancel existing appointments. Appointment
starts are offered every 30 minutes for the next 30 calendar days. Service
durations determine how long a request holds time. Working Today controls
discovery and does not change the appointment schedule.

Clients use Book appointment on a barber's profile to open a booking popup.
Requests remain pending and hold their time until the barber approves or
declines. Clients can see their
appointments via History and cancel pending or approved requests at any time.
Declining or cancelling releases the held time. No in-app payment or appointment
reminders are included. The popup shows email and text reminder options as
unavailable and does not collect contact information. Email and SMS providers
must be chosen and configured before reminders can be implemented; the intended
schedule is 24 hours and one hour before approved appointments. An older active
appointment without a duration must be resolved before new requests can be
accepted for that barber.

Deploy `booking` and the updated `manageAppointmentStatus` Cloud Functions
together before using this flow against Firebase. Cloud Functions deployment
requires the Firebase Blaze plan. The functions have not been deployed merely
by building the Android app; the app will show an error if they are unavailable.

### Favorites and availability alerts

Clients can save a barber from Find Barbers or a teacher from an Academy class
profile. The Favorites menu lists each saved role separately and has an alert
switch for each favorite. Alerts are enabled when a favorite is first saved.
The app shows a short in-app note when the provider switches on their status,
and can also send a phone notification if Android notification permission is
granted. Notification delivery depends on connectivity and Firebase Cloud
Messaging. Android 13 and later require notification permission.

Teachers use their separate Teaching Today switch on the barber dashboard;
turning it on requires teacher approval and a public profile. Both status
switches remain on until switched off. Alerts are sent on an off-to-on
transition, not repeatedly while a status stays on.

Deploy the updated Firestore rules and the `favoritePresenceChanged` and
`favoriteAlertCreated` Cloud Functions before testing this feature against
Firebase. Cloud Functions deployment and FCM must be enabled for the project.
Test phone notifications on a device with Google Play services.

### Account settings

Open Settings from the navigation menu to switch between English and Spanish.
Email/password users can open the Change password dialog and enter their current
password. Users of other sign-in providers manage their passwords with those
providers.

### Prerequisites
- Android Studio (latest version)
- JDK 11 or higher
- Firebase account
- Razorpay account (for payment integration)

### Step 1: Firebase Setup

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Create a new project named "NearBarbers"
3. Add Android app with package name: `com.nearbarbers.app`
4. Download `google-services.json`
5. Place it in the `app/` directory of your project structure

### Step 2: Google Services Configuration

If you haven't received `google-services.json`:

1. In Firebase Console, go to Project Settings
2. Download the JSON file
3. Place it in `app/google-services.json`

### Step 3: Enable Firebase Services

In Firebase Console, enable the following:

1. **Authentication**
   - Enable Email/Password authentication

2. **Firestore Database** (for future enhancements)
   - Create a Firestore database in test mode (for development)
   - Rules: Allow read/write for authenticated users

3. **Cloud Storage** (for user profiles/images)
   - Enable Cloud Storage
   - Set appropriate security rules

### Step 4: Build and Run

```bash
# Build the project
./gradlew build

# Run on emulator or device
./gradlew installDebug
```

## Project Structure

```
app/
├── src/
│   └── main/
│       ├── java/com/nearbarbers/app/
│       │   ├── core/
│       │   │   ├── base/
│       │   │   ├── navigation/
│       │   │   └── theme/
│       │   ├── data/
│       │   │   ├── auth/
│       │   │   ├── barber/
│       │   │   ├── booking/
│       │   │   └── payment/
│       │   ├── di/
│       │   ├── domain/
│       │   │   ├── auth/
│       │   │   ├── barber/
│       │   │   ├── booking/
│       │   │   └── payment/
│       │   ├── presentation/
│       │   │   ├── auth/
│       │   │   ├── barber/
│       │   │   ├── booking/
│       │   │   ├── confirmation/
│       │   │   └── payment/
│       │   ├── MainActivity.kt
│       │   └── NearBarbersApp.kt
│       └── AndroidManifest.xml
└── build.gradle.kts
```

## Feature Implementation Status

### ✅ Completed Features

1. **Authentication**
   - Login screen with email/password
   - Firebase authentication integration
   - Session management

2. **Barber Management**
   - Barber list screen with ratings
   - Barber selection
   - Mock data for testing

3. **Booking System**
   - Barber-defined weekly hours and service duration
   - Client requests, barber approval, and client cancellation
   - Server-validated availability with no in-app payment

4. **Payment Integration**
   - Payment screen UI
   - Tip calculator (5%, 10%, 15%, 20%)
   - Mock payment processing ready for Razorpay integration
   - Payment success/failure handling

5. **Confirmation**
   - Booking confirmation screen
   - Success messaging

### 📋 To-Do Features

1. **Schedule exceptions**
   - Add support for dates that differ from the regular weekly schedule

2. **Razorpay Integration**
   - Uncomment Razorpay dependency in build.gradle
   - Implement actual payment processing
   - Handle payment callbacks

3. **Firestore Integration**
   - Replace mock data sources with Firestore queries
   - Replace remaining mock data sources

4. **User Profiles**
   - User profile screen
   - Booking history
   - Payment history

5. **Notifications**
   - Firebase Cloud Messaging setup
   - Appointment reminders
   - Payment confirmation notifications

## Key Dependencies

- **Jetpack Compose**: UI framework (1.4.3+)
- **Hilt**: Dependency injection
- **Firebase**: Authentication, Firestore, Storage, Cloud Messaging
- **Coroutines**: Async operations
- **Material3**: Design system

## Code Style Guidelines

- **Classes**: `UpperCamelCase` (e.g., `LoginScreen`, `BarberViewModel`)
- **Functions/Variables**: `lowerCamelCase` (e.g., `calculateTip()`, `selectedBarber`)
- **Constants**: `UPPER_SNAKE_CASE` (e.g., `MAX_BOOKING_DAYS`)
- **Composables**: Name ends with `Screen` or `Component`
- **ViewModels**: Name ends with `ViewModel`, extend `BaseViewModel`

## Theme Colors

- **Primary Teal**: #2A9D8F
- **Secondary Dark Blue**: #264653
- **Accent Gold**: #E9C46A
- **Success Green**: #2ECC71
- **Error Red**: #E74C3C
- **Background Light**: #F8F9FA
- **Background Dark**: #1A1A1A

## Navigation Routes

- `login` → Login screen
- `barber_list` → Barber selection
- `booking/{barberId}` → Appointment request
- `payment` → Payment processing
- `confirmation` → Booking confirmation

## Testing

Some legacy screens and payment data sources still use mock data. Appointment
requests use Firestore through callable functions rather than those mocks.

## Razorpay Integration

To enable Razorpay payments:

1. Add dependency in `build.gradle.kts`:
   ```kotlin
   implementation("com.razorpay:checkout:1.6.33")
   ```

2. Initialize in your payment view model:
   ```kotlin
   val razorpay = Razorpay(this, "your_api_key")
   ```

3. Process payment with actual transaction data

## Firestore Structure (Recommended)

```
users/
  ├── {userId}/
  │   ├── email: String
  │   ├── phone: String
  │   └── createdAt: Timestamp

barbers/
  ├── {barberId}/
  │   ├── name: String
  │   ├── specialty: String
  │   ├── rating: Double
  │   ├── availableSlots: Array<String>
  │   └── services: Array<String>

bookings/
  ├── {bookingId}/
  │   ├── userId: String
  │   ├── barberId: String
  │   ├── date: Date
  │   ├── time: String
  │   ├── service: String
  │   ├── totalAmount: Double
  │   ├── tipAmount: Double
  │   ├── status: String
  │   └── createdAt: Timestamp

payments/
  ├── {paymentId}/
  │   ├── bookingId: String
  │   ├── userId: String
  │   ├── amount: Double
  │   ├── transactionId: String
  │   ├── status: String
  │   └── timestamp: Timestamp
```

## Troubleshooting

### Firebase Connection Issues
- Ensure `google-services.json` is in the `app/` directory
- Check Firebase project settings and ensure Android app is registered
- Verify package name matches: `com.nearbarbers.app`

### Gradle Build Errors
- Clean and rebuild: `./gradlew clean build`
- Update dependencies to latest stable versions
- Check JDK version (11+)

### Navigation Issues
- Ensure all composable routes are registered in `AppNavGraph`
- Verify navigation parameters match between screens

## Support & Documentation

- [Jetpack Compose Documentation](https://developer.android.com/jetpack/compose)
- [Firebase Documentation](https://firebase.google.com/docs)
- [Razorpay Documentation](https://razorpay.com/docs/)
- [Hilt Documentation](https://developer.android.com/training/dependency-injection/hilt-android)

---

**Last Updated**: March 16, 2026
**Project Version**: 1.0
**Status**: Production Ready (with mock data)
