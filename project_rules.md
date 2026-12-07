# NearBarbers - Development Rules

## 📱 Technical Stack
- Language: Kotlin only (no Java)
- UI Framework: Jetpack Compose (version 1.4.3+) - no XML layouts
- Architecture: MVVM with clean architecture (data/domain/presentation)
- Backend: Firebase (Authentication, Firestore, Storage, Cloud Messaging)
- Payments: Razorpay/Stripe SDK integration
- Dependency Injection: Hilt
- Async Operations: Coroutines + Flow

## Authentication
- **Sign-up:** User chooses account type **Client** or **Barber**, provides a full name and a public ID name. A generated six-digit suffix is appended, and the profile (`email`, `role`, `fullName`, `publicId`) and `publicIds/{publicId}` reservation are created atomically.
- **Login:** Email and password only—no role tabs. After sign-in, app resolves **ADMIN** via configured admin email (`AuthConstants`), otherwise reads `role` from Firestore; if missing, defaults to **CLIENT**.
- **Firestore:** Rules must allow authenticated users to read/write their own `users/{userId}` document so role can be saved and read.

## 🎨 Code Style
- Class names: UpperCamelCase (e.g., `BookingScreen`, `BarberRepository`)
- Functions/variables: lowerCamelCase (e.g., `calculateTip()`, `selectedBarber`)
- Constants: UPPER_SNAKE_CASE (e.g., `MAX_BOOKING_DAYS = 30`)
- Composables: Name ends with Screen/Component (e.g., `BarberListScreen`, `TipSliderComponent`)
- ViewModels: Must extend `BaseViewModel` with loading/error state management


## 💳 Payment & Tipping Rules
- Tip calculation: Follow Google's tip calculator pattern [citation:1]
- Payment integration: Use Razorpay/Stripe SDK with proper error handling
- Transaction flow: Always show loading states during payment processing
- Receipts: Generate and store payment receipts in Firestore

# NearBarbers Brand Guidelines

## Colors
- Primary Teal: #2A9D8F (used for primary buttons, selected states)
- Secondary Dark Blue: #264653 (used for headers, navigation)
- Accent Gold: #E9C46A (used for highlights, ratings)
- Success Green: #2ECC71 (used for available slots)
- Error Red: #E74C3C (used for errors, unavailable slots)
- Background Light: #F8F9FA (light theme background)
- Background Dark: #1A1A1A (dark theme background)

## Typography
- Headings: Poppins Bold (size 24sp, 20sp, 18sp)
- Body Text: Inter Regular (size 16sp, 14sp)
- Captions: Inter Light (size 12sp)

## UI Elements
- Buttons: Fully rounded (50% height), primary teal background
- Cards: 12dp rounded corners, subtle elevation
- Icons: Outlined style, 24dp size
- Loading: Skeleton shimmer effect (teal tint)
- Empty states: Custom illustrations with brand colors

## 📂 Project Structure

Name: Generate Booking Screen
Instruction: Create a Jetpack Compose booking screen with:
- Date/time slot selection
- Barber selection dropdown
- Service selection with pricing
- Tip calculation slider (5%, 10%, 15%, 20%, custom)
- "Book Appointment" button
Follow Material3 design guidelines and use the project's theme


Name: Generate Payment Fragment
Instruction: Create a payment integration component that:
- Initializes Razorpay/Stripe SDK
- Handles payment success/failure callbacks
- Includes tip amount from previous screen
- Shows loading state during transaction
- Saves payment receipt to Firestore
Use proper error handling and follow the payment rules in project_rules.md


Name: Generate Barber ViewModel
Instruction: Create a ViewModel for barber list feature that:
- Extends BaseViewModel (with loading/error states)
- Fetches barbers from Firebase using repository pattern
- Filters by availability and services
- Uses StateFlow for UI state
- Implements proper error handling with retry logic



## 🎨 Brand Assets for Cursor Prompts

### Prompt 1: Generate App Theme
```kotlin
// Prompt: "Create a Jetpack Compose theme for NearBarbers app with:
// - Brand colors: primary (#2A9D8F - teal), secondary (#264653 - dark blue), accent (#E9C46A - gold)
// - Typography: Use Poppins for headings, Inter for body text
// - Shape: Medium rounded corners (12dp) for cards, fully rounded for buttons
// - Dark theme support with appropriate color variations
// Name the theme file NearBarbersTheme.kt and place in core/theme/"