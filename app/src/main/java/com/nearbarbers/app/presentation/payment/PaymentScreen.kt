package com.nearbarbers.app.presentation.payment

import androidx.compose.foundation.layout.*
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
import com.nearbarbers.app.domain.payment.PaymentStatus

@Composable
fun PaymentScreen(
    viewModel: PaymentViewModel = hiltViewModel(),
    onPaymentSuccess: () -> Unit,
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
                title = "Payment",
                subtitle = "Complete your booking",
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
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when {
                    isLoading || uiState.isProcessing -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(64.dp),
                            color = Color(0xFF2A9D8F),
                            strokeWidth = 4.dp
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Processing Payment...",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    uiState.paymentStatus == PaymentStatus.SUCCESS -> {
                        PaymentSuccessContent(
                            transactionId = uiState.transactionId ?: "",
                            amount = uiState.totalAmount,
                            onContinue = onPaymentSuccess
                        )
                    }
                    uiState.paymentStatus == PaymentStatus.FAILED -> {
                        PaymentFailedContent(
                            errorMessage = errorMessage,
                            onRetry = { viewModel.retryPayment() }
                        )
                    }
                    else -> {
                        PaymentPendingContent(
                            amount = uiState.totalAmount,
                            tipAmount = uiState.tipAmount,
                            onPayClick = { viewModel.processPayment() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentPendingContent(
    amount: Double,
    tipAmount: Double,
    onPayClick: () -> Unit
) {
    Text(
        text = "Order Summary",
        style = MaterialTheme.typography.headlineSmall.copy(
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    )

    Spacer(modifier = Modifier.height(32.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            PaymentRow(label = "Service Amount", value = String.format("$%.2f", amount - tipAmount))
            Spacer(modifier = Modifier.height(12.dp))
            PaymentRow(label = "Tip", value = String.format("$%.2f", tipAmount))
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.Gray.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(16.dp))
            PaymentRow(
                label = "Total Amount",
                value = String.format("$%.2f", amount),
                isBold = true
            )
        }
    }

    Spacer(modifier = Modifier.height(32.dp))

    Text(
        text = "Click 'Pay Now' to proceed with Razorpay payment",
        style = MaterialTheme.typography.bodySmall,
        color = Color.Gray
    )

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onPayClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = MaterialTheme.shapes.large,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF2A9D8F)
        )
    ) {
        Text(
            text = "Pay Now",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun PaymentSuccessContent(
    transactionId: String,
    amount: Double,
    onContinue: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D5016)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "✓",
                style = MaterialTheme.typography.displayLarge,
                color = Color(0xFF2ECC71)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Payment Successful",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = Color.White)
            )
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Transaction Details",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
            )
            Spacer(modifier = Modifier.height(12.dp))
            PaymentRow(label = "Amount", value = String.format("$%.2f", amount))
            Spacer(modifier = Modifier.height(8.dp))
            PaymentRow(label = "Transaction ID", value = transactionId, isBold = true)
        }
    }

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onContinue,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = MaterialTheme.shapes.large,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF2A9D8F)
        )
    ) {
        Text("Continue")
    }
}

@Composable
private fun PaymentFailedContent(
    errorMessage: String?,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3B1E1E)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "✗",
                style = MaterialTheme.typography.displayLarge,
                color = Color(0xFFE74C3C)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Payment Failed",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = Color.White)
            )
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = errorMessage ?: "An error occurred during payment. Please try again.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFE74C3C)
        )
    }

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onRetry,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = MaterialTheme.shapes.large,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF2A9D8F)
        )
    ) {
        Text("Retry Payment")
    }
}

@Composable
private fun PaymentRow(
    label: String,
    value: String,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White
        )
        Text(
            text = value,
            style = if (isBold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = Color.White)
            else MaterialTheme.typography.bodyMedium.copy(color = Color.White)
        )
    }
}
