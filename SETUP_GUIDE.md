# NearBarbers - Complete Setup Guide

## Project Overview

NearBarbers is a Kotlin-based Android application built with Jetpack Compose that allows users to book barber appointments with integrated payment processing through Razorpay.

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
- **booking/**: Mock booking data source (can be replaced with Firestore)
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
   - Date/time selection ready for implementation
   - Service selection with pricing
   - Barber selection
   - Appointment booking

4. **Payment Integration**
   - Payment screen UI
   - Tip calculator (5%, 10%, 15%, 20%)
   - Mock payment processing ready for Razorpay integration
   - Payment success/failure handling

5. **Confirmation**
   - Booking confirmation screen
   - Success messaging

### 📋 To-Do Features

1. **Date/Time Picker**
   - Implement Material DatePicker for appointment dates
   - Add time slot selection from barber's availability

2. **Razorpay Integration**
   - Uncomment Razorpay dependency in build.gradle
   - Implement actual payment processing
   - Handle payment callbacks

3. **Firestore Integration**
   - Replace mock data sources with Firestore queries
   - Store bookings in Firestore
   - Retrieve booking history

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
- `booking` → Appointment booking
- `payment` → Payment processing
- `confirmation` → Booking confirmation

## Testing

Mock data is available for all features:
- Sample barbers with ratings and availability
- Sample services with pricing
- Mock payment processing

Replace mock data sources with actual Firestore queries for production.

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
