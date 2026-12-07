package com.nearbarbers.app.presentation.booking

import androidx.compose.foundation.background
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
import com.nearbarbers.app.core.components.NearBarbersTopBar
import com.nearbarbers.app.domain.booking.Service

@Composable
fun BookingScreen(
    viewModel: BookingViewModel = hiltViewModel(),
    onProceedToPayment: (tipAmount: Double, totalAmount: Double) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    Scaffold(
        topBar = {
            NearBarbersTopBar(
                title = "Book Appointment",
                subtitle = "Select your service and tip",
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = Color(0xFF121212)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (errorMessage != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            color = Color(0xFFE74C3C),
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Text(
                    text = "Barber: ${uiState.selectedBarber?.name ?: "Not selected"}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = uiState.selectedBarber?.specialty ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Select Service",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (isLoading && uiState.services.isEmpty()) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally), color = Color(0xFF2A9D8F))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(uiState.services.size) { index ->
                            val service = uiState.services[index]
                            ServiceCard(
                                service = service,
                                isSelected = uiState.selectedService?.name == service.name,
                                onClick = { viewModel.selectService(service) }
                            )
                            if (index < uiState.services.size - 1) {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Tip Percentage",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
                )
                Spacer(modifier = Modifier.height(12.dp))

                TipSlider(
                    selectedPercent = uiState.tipPercentage,
                    onPercentChange = { viewModel.updateTipPercentage(it) }
                )

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        PriceRow(
                            label = "Service",
                            price = uiState.selectedService?.price ?: 0.0
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        PriceRow(
                            label = "Tip",
                            price = (uiState.selectedService?.price ?: 0.0) * uiState.tipPercentage
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.Gray.copy(alpha = 0.3f))
                        PriceRow(
                            label = "Total",
                            price = (uiState.selectedService?.price ?: 0.0) * (1 + uiState.tipPercentage),
                            isBold = true
                        )
                    }
                }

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
                        Text(text = "Proceed to Payment")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ServiceCard(
    service: Service,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF2A9D8F).copy(alpha = 0.2f) else Color(0xFF1E1E1E)
        ),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(2.dp),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2A9D8F)) else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = service.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = Color.White))
                Text(
                    text = "${service.durationMinutes} mins",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            Text(
                text = "$${"%.2f".format(service.price)}",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = Color.White)
            )
        }
    }
}

@Composable
private fun TipSlider(
    selectedPercent: Float,
    onPercentChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0.05f, 0.10f, 0.15f, 0.20f).forEach { percent ->
                Text(
                    text = "${(percent * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedPercent == percent) Color(0xFF2A9D8F) else Color.Gray
                )
            }
        }

        Slider(
            value = selectedPercent,
            onValueChange = { onPercentChange(it.coerceIn(0.05f, 0.20f)) },
            valueRange = 0.05f..0.20f,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF2A9D8F),
                activeTrackColor = Color(0xFF2A9D8F)
            )
        )

        Text(
            text = "Selected: ${(selectedPercent * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF2A9D8F),
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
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
            style = if (isBold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
            else MaterialTheme.typography.bodyMedium.copy(color = Color.White)
        )
        Text(
            text = "$${"%.2f".format(price)}",
            style = if (isBold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
            else MaterialTheme.typography.bodyMedium.copy(color = Color.White)
        )
    }
}
