package com.nearbarbers.app.presentation.barber

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.components.BarberBackground
import com.nearbarbers.app.core.components.NearBarbersTopBar
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.presentation.messages.LocalMessageNavigation

@Composable
fun BarberDashboardScreen(
    viewModel: BarberDashboardViewModel = hiltViewModel(),
    verification: BarberVerificationViewModel = hiltViewModel(),
    onNavigateToHome: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onNavigateToVerification: () -> Unit,
    onNavigateToAppointments: () -> Unit,
    onViewPublicProfile: (Barber) -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val verificationState by verification.uiState.collectAsState()
    val isSpanish = LocalAppLanguage.current == AppLanguage.SPANISH
    val messages = LocalMessageNavigation.current
    var showVerificationDialog by remember { mutableStateOf(false) }

    if (showVerificationDialog) {
        AlertDialog(
            onDismissRequest = { showVerificationDialog = false },
            title = { Text(if (verificationState.status == "APPROVED") {
                if (isSpanish) "Disponibilidad no disponible" else "Availability unavailable"
            } else if (isSpanish) "Verificación requerida" else "Verification required") },
            text = {
                Text(
                    if (verificationState.status == "APPROVED") {
                        if (isSpanish) "La publicación de disponibilidad aún no está disponible."
                        else "Publishing availability is not available yet."
                    } else if (isSpanish) "Debes verificarte antes de publicar disponibilidad o aceptar citas."
                    else "You need to be verified before posting availability or accepting bookings."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showVerificationDialog = false
                    if (verificationState.status != "APPROVED") onNavigateToVerification()
                }) {
                    Text(if (verificationState.status == "APPROVED") {
                        if (isSpanish) "Cerrar" else "Close"
                    } else if (isSpanish) "Verificar" else "Verify")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVerificationDialog = false }) {
                    Text(if (isSpanish) "Cerrar" else "Close")
                }
            }
        )
    }

    // ✅ Refresh data whenever the screen is shown
    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Scaffold(
        topBar = {
            NearBarbersTopBar(
                title = "Barber Dashboard",
                subtitle = "Manage your schedule",
                onNavigateBack = null,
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
            Box(modifier = Modifier.fillMaxSize()) {
                BarberBackground()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    // ✅ WORK STATUS TOGGLE
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (uiState.isWorkingToday) Color(0xFF2D5016) else Color(0xFF3B1E1E)
                        ),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(20.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.isWorkingToday) "You're Working Today" else "You're Off Today",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                                Text(
                                    text = if (uiState.isWorkingToday) 
                                        "Clients can book slots. Your status will stay ON until you toggle it off." 
                                        else if (verificationState.error != null) {
                                            if (isSpanish) "No se pudo cargar el estado de verificación."
                                            else "Verification status could not be loaded."
                                        } else if (verificationState.status == "APPROVED") {
                                            if (isSpanish) "La publicación de disponibilidad aún no está disponible."
                                            else "Publishing availability is not available yet."
                                        } else if (isSpanish) "La disponibilidad y las citas requieren verificación de un administrador."
                                        else "Availability and bookings require administrator verification.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            
                            Box(contentAlignment = Alignment.Center) {
                                Switch(
                                    checked = uiState.isWorkingToday,
                                    onCheckedChange = {
                                        if (it) showVerificationDialog = true
                                        else viewModel.toggleWorkingStatus(false)
                                    },
                                    enabled = !isLoading,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF4CAF50),
                                        uncheckedThumbColor = Color.Gray,
                                        uncheckedTrackColor = Color(0xFF2A2A2A),
                                        disabledCheckedTrackColor = Color(0xFF4CAF50).copy(alpha = 0.5f),
                                        disabledUncheckedTrackColor = Color(0xFF2A2A2A).copy(alpha = 0.5f)
                                    )
                                )
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                    }

                    TextButton(onClick = onNavigateToVerification) {
                        Text(if (isSpanish) "Ver requisitos de verificación" else "View verification requirements", color = Color(0xFF4CAF50))
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        DashboardActionCard(
                            title = "History",
                            icon = Icons.Default.History,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToHistory
                        )
                        DashboardActionCard(
                            title = "Shop",
                            icon = Icons.Default.Store,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToShop
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        DashboardActionCard(
                            title = "Edit Profile",
                            icon = Icons.Default.Settings,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToProfile
                        )
                        DashboardActionCard(
                            title = "View Public",
                            icon = Icons.Default.Visibility,
                            modifier = Modifier.weight(1f),
                            onClick = { 
                                uiState.currentBarber?.let { onViewPublicProfile(it) }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        DashboardActionCard(
                            title = if (isSpanish) "Mensajes" else "Messages",
                            icon = Icons.Default.Message,
                            modifier = Modifier.weight(1f),
                            hasUnread = messages?.hasUnread == true,
                            onClick = { messages?.open?.invoke() }
                        )
                        DashboardActionCard(
                            title = if (isSpanish) "Citas" else "Appointments",
                            icon = Icons.Default.Event,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToAppointments
                        )
                    }
                    if (messages?.inboxError == true) {
                        Text(
                            if (isSpanish) "No se pudieron cargar los mensajes." else "Could not load messages.",
                            color = Color(0xFFFF8A80)
                        )
                    }
                    Spacer(modifier = Modifier.height(40.dp))
                }

            }
        }
    }
}

@Composable
private fun DashboardActionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    hasUnread: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E).copy(alpha = 0.7f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box {
                Icon(imageVector = icon, contentDescription = null, tint = Color(0xFF4CAF50))
                if (hasUnread) Box(Modifier.align(Alignment.TopEnd).size(8.dp).background(Color.Red, CircleShape))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, color = Color.White, style = MaterialTheme.typography.labelLarge)
        }
    }
}
