# Quick Start: Using Language Switching

## 1. Update Navigation to Include Settings

Add Settings screen to `AppNavGraph.kt`:

```kotlin
package com.nearbarbers.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.nearbarbers.app.presentation.auth.login.LoginScreen
import com.nearbarbers.app.presentation.barber.BarberListScreen
import com.nearbarbers.app.presentation.booking.BookingScreen
import com.nearbarbers.app.presentation.confirmation.ConfirmationScreen
import com.nearbarbers.app.presentation.payment.PaymentScreen
import com.nearbarbers.app.presentation.settings.SettingsScreen
import com.google.firebase.auth.FirebaseAuth

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid ?: "anonymous"
    
    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("barber_list") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("barber_list") {
            BarberListScreen(
                onBarberSelected = { barber ->
                    navController.navigate("booking")
                }
            )
        }

        composable("booking") {
            BookingScreen(
                onProceedToPayment = { tipAmount, totalAmount ->
                    navController.navigate("payment")
                }
            )
        }

        composable("payment") {
            PaymentScreen(
                onPaymentSuccess = {
                    navController.navigate("confirmation") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("confirmation") {
            ConfirmationScreen(
                onNewBooking = {
                    navController.navigate("barber_list") {
                        popUpTo("barber_list") { inclusive = true }
                    }
                }
            )
        }

        // Add Settings screen
        composable("settings") {
            SettingsScreen(
                userId = currentUserId,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}
```

## 2. Add Settings Button to Your Screens

### Example: In BarberListScreen

```kotlin
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.IconButton

@Composable
fun BarberListScreen(
    viewModel: BarberViewModel = hiltViewModel(),
    onBarberSelected: (Barber) -> Unit,
    onSettingsClick: () -> Unit  // Add this parameter
) {
    // ... existing code ...
    
    Column(modifier = Modifier.fillMaxSize()) {
        // Add TopAppBar with Settings
        TopAppBar(
            title = { Text("Select a Barber") },
            actions = {
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color(0xFF2A9D8F)
            )
        )
        
        // ... rest of screen ...
    }
}
```

### Update Navigation Call

```kotlin
composable("barber_list") {
    BarberListScreen(
        onBarberSelected = { barber ->
            navController.navigate("booking")
        },
        onSettingsClick = {
            navController.navigate("settings")
        }
    )
}
```

## 3. Update Screens to Use Localized Strings

### Pattern 1: Simple Text Replacement

Before:
```kotlin
@Composable
fun BookingScreen() {
    Text("Book Appointment")
    Text("Select Service")
    Text("Tip Percentage")
    Button { Text("Proceed to Payment") }
}
```

After:
```kotlin
@Composable
fun BookingScreen() {
    val strings = currentStrings()
    
    Text(strings.bookAppointment)
    Text(strings.selectService)
    Text(strings.tipPercentage)
    Button { Text(strings.proceedToPayment) }
}
```

### Pattern 2: Error Messages

Before:
```kotlin
if (selectedService == null) {
    setError("Please select a service")
}
```

After:
```kotlin
@Composable
fun BookingScreen() {
    val strings = currentStrings()
    
    if (selectedService == null) {
        setError(strings.serviceNotSelected)
    }
}
```

## 4. Complete Example: Update BookingScreen

```kotlin
package com.nearbarbers.app.presentation.booking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.localization.currentStrings
import com.nearbarbers.app.domain.booking.Service

@Composable
fun BookingScreen(
    viewModel: BookingViewModel = hiltViewModel(),
    onProceedToPayment: (tipAmount: Double, totalAmount: Double) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    
    // GET LOCALIZED STRINGS
    val strings = currentStrings()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF8F9FA)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = strings.bookAppointment,  // LOCALIZED
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF264653)
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "${strings.barberName}: ${uiState.selectedBarber?.name ?: strings.selectBarber}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = strings.selectService,  // LOCALIZED
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            if (isLoading && uiState.services.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(uiState.services.size) { index ->
                        val service = uiState.services[index]
                        ServiceCard(
                            service = service,
                            isSelected = uiState.selectedService?.name == service.name,
                            onClick = { viewModel.selectService(service) },
                            strings = strings  // PASS STRINGS
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = strings.tipPercentage,  // LOCALIZED
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )

            TipSlider(
                selectedPercent = uiState.tipPercentage,
                onPercentChange = { viewModel.updateTipPercentage(it) },
                strings = strings  // PASS STRINGS
            )

            Spacer(modifier = Modifier.height(24.dp))

            PriceSummary(
                servicePrice = uiState.selectedService?.price ?: 0.0,
                tipPercent = uiState.tipPercentage,
                strings = strings  // PASS STRINGS
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    uiState.selectedService?.let { service ->
                        val tipAmount = service.price * uiState.tipPercentage
                        val totalAmount = service.price + tipAmount
                        onProceedToPayment(tipAmount, totalAmount)
                    }
                },
                enabled = !isLoading && uiState.selectedService != null && uiState.selectedBarber != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2A9D8F)
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(strings.proceedToPayment)  // LOCALIZED
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ServiceCard(
    service: Service,
    isSelected: Boolean,
    onClick: () -> Unit,
    strings: com.nearbarbers.app.core.localization.LocalizedStrings
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF2A9D8F).copy(alpha = 0.1f) else Color.White
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(service.name)
            Text("$${String.format("%.2f", service.price)}")
        }
    }
}

@Composable
private fun TipSlider(
    selectedPercent: Float,
    onPercentChange: (Float) -> Unit,
    strings: com.nearbarbers.app.core.localization.LocalizedStrings
) {
    Slider(
        value = selectedPercent,
        onValueChange = { onPercentChange(it.coerceIn(0.05f, 0.20f)) },
        valueRange = 0.05f..0.20f
    )
    
    Text(
        text = "${(selectedPercent * 100).toInt()}%",
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun PriceSummary(
    servicePrice: Double,
    tipPercent: Float,
    strings: com.nearbarbers.app.core.localization.LocalizedStrings
) {
    val tipAmount = servicePrice * tipPercent
    val totalAmount = servicePrice + tipAmount
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F9F7))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            PriceRow(
                label = strings.serviceAmount,
                price = servicePrice
            )
            Spacer(modifier = Modifier.height(8.dp))
            PriceRow(
                label = strings.tip,
                price = tipAmount
            )
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            PriceRow(
                label = strings.totalAmount,
                price = totalAmount,
                isBold = true
            )
        }
    }
}

@Composable
private fun PriceRow(
    label: String,
    price: Double,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (isBold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "$${String.format("%.2f", price)}",
            style = if (isBold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.bodyMedium
        )
    }
}
```

## 5. CommonPatterns to Apply

### Always Import at Top

```kotlin
import com.nearbarbers.app.core.localization.currentStrings
```

### Always Call Once Per Screen

```kotlin
@Composable
fun MyScreen() {
    val strings = currentStrings()  // Call once at top
    
    // Now use strings.xxx throughout screen
}
```

### Never Mix Hard-Coded with Localized

❌ DON'T:
```kotlin
Text("Book Now")  // Hard-coded
Button { Text(strings.bookButton) }  // Localized
```

✅ DO:
```kotlin
Text(strings.bookAppointment)
Button { Text(strings.proceedToPayment) }
```

## 6. Running the App with Languages

```bash
# Build and run
./gradlew installDebug

# In app:
1. Login
2. Navigate to Settings (gear icon)
3. Select different language
4. See all text update
5. Close and reopen app
6. Language persists ✓
```

---

**Ready to implement? Start with BookingScreen and PaymentScreen!**
