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
    onNavigateToHome: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onNavigateToVerification: () -> Unit,
    onNavigateToAppointments: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onViewPublicProfile: (Barber) -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isSpanish = LocalAppLanguage.current == AppLanguage.SPANISH
    val messages = LocalMessageNavigation.current
    var showPublicProfileSetup by remember { mutableStateOf(false) }
    var showTeacherApproval by remember { mutableStateOf(false) }

    // ✅ Refresh data whenever the screen is shown
    LaunchedEffect(Unit) {
        viewModel.refresh()
    }
    LaunchedEffect(uiState.profileSaveVersion) {
        if (uiState.profileSaveVersion > 0) showPublicProfileSetup = false
    }
    if (showTeacherApproval) {
        AlertDialog(
            onDismissRequest = { showTeacherApproval = false },
            title = { Text(if (isSpanish) "Aprobación docente" else "Teacher approval") },
            text = { Text(if (isSpanish) "Se necesita aprobación docente para activar el estado de enseñanza." else "Teacher approval is required to turn on teaching status.") },
            confirmButton = {
                TextButton(onClick = { showTeacherApproval = false; onNavigateToVerification() }) {
                    Text(if (isSpanish) "Panel de docente" else "Teacher dashboard")
                }
            },
            dismissButton = { TextButton(onClick = { showTeacherApproval = false }) { Text(if (isSpanish) "Cancelar" else "Cancel") } }
        )
    }

    if (showPublicProfileSetup) {
        var name by remember { mutableStateOf(uiState.currentBarber?.name ?: "") }
        var city by remember { mutableStateOf(uiState.currentBarber?.city ?: "") }
        var specialty by remember { mutableStateOf(uiState.currentBarber?.specialty ?: "") }
        AlertDialog(
            onDismissRequest = {
                if (!isLoading) {
                    showPublicProfileSetup = false
                    viewModel.dismissError()
                }
            },
            title = { Text(if (isSpanish) "Perfil público" else "Public profile") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (isSpanish) "Tu nombre, ciudad y especialidad serán visibles para los usuarios."
                        else "Your name, city, and specialty will be visible to users."
                    )
                    OutlinedTextField(name, { name = it }, label = { Text(if (isSpanish) "Nombre público" else "Public name") }, singleLine = true, enabled = !isLoading)
                    OutlinedTextField(city, { city = it }, label = { Text(if (isSpanish) "Ciudad (opcional)" else "City (optional)") }, singleLine = true, enabled = !isLoading)
                    OutlinedTextField(specialty, { specialty = it }, label = { Text(if (isSpanish) "Especialidad (opcional)" else "Specialty (optional)") }, singleLine = true, enabled = !isLoading)
                    errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = !isLoading, onClick = { viewModel.savePublicProfile(name, city, specialty) }) {
                    Text(if (isSpanish) "Guardar perfil" else "Save profile")
                }
            },
            dismissButton = {
                TextButton(enabled = !isLoading, onClick = { showPublicProfileSetup = false; viewModel.dismissError() }) {
                    Text(if (isSpanish) "Cancelar" else "Cancel")
                }
            }
        )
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
                                    text = if (uiState.isWorkingToday) {
                                        if (isSpanish) "Trabajas hoy" else "You're Working Today"
                                    } else {
                                        if (isSpanish) "Hoy no trabajas" else "You're Off Today"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                                Text(
                                    text = if (uiState.isWorkingToday) {
                                        if (isSpanish) "Apareces en Buscar barberos hasta que desactives el estado."
                                        else "You're visible in Find Barbers until you switch off."
                                    } else if (isSpanish) "Activa este estado para aparecer en Buscar barberos."
                                    else "Switch on to appear in Find Barbers.",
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
                                        if (it && !uiState.profileExists) {
                                            viewModel.dismissError()
                                            showPublicProfileSetup = true
                                        } else viewModel.toggleWorkingStatus(it)
                                    },
                                    enabled = !isLoading && uiState.profileLoaded,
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

                    if (errorMessage != null && !showPublicProfileSetup) {
                        Text(errorMessage ?: "", color = Color(0xFFFF8A80))
                        if (!uiState.profileLoaded || !uiState.teacherStatusLoaded) {
                            TextButton(onClick = viewModel::refresh) {
                                Text(if (isSpanish) "Reintentar" else "Retry")
                            }
                        }
                    }
                    if (uiState.profileLoaded && uiState.basicProfile) {
                        TextButton(onClick = { viewModel.dismissError(); showPublicProfileSetup = true }, enabled = !isLoading) {
                            Text(if (isSpanish) "Editar perfil público" else "Edit public profile", color = Color(0xFF4CAF50))
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (uiState.isTeachingToday) Color(0xFF163E35) else Color(0xFF1E2A31)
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
                                    text = if (uiState.isTeachingToday) {
                                        if (isSpanish) "Enseñas hoy" else "You're Teaching Today"
                                    } else {
                                        if (isSpanish) "Hoy no enseñas" else "You're Not Teaching Today"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                                Text(
                                    text = if (isSpanish) "Este estado es independiente de tu estado de barbero."
                                    else "This status is separate from your barber status.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Switch(
                                checked = uiState.isTeachingToday,
                                onCheckedChange = {
                                    if (it && !uiState.teacherApproved) showTeacherApproval = true
                                    else if (it && !uiState.profileExists) showPublicProfileSetup = true
                                    else viewModel.toggleTeachingStatus(it)
                                },
                                enabled = !isLoading && uiState.profileLoaded && uiState.teacherStatusLoaded,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF4CAF50),
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = Color(0xFF2A2A2A)
                                )
                            )
                        }
                    }

                    if (uiState.teacherStatusFailed) {
                        Text(
                            if (isSpanish) "No se pudo cargar la verificación docente." else "Couldn't load teacher verification.",
                            color = Color(0xFFFF8A80)
                        )
                        TextButton(onClick = viewModel::refresh) { Text(if (isSpanish) "Reintentar" else "Retry") }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onNavigateToVerification) {
                        Text(
                            if (isSpanish) "Abrir panel de docente" else "Open teacher dashboard",
                            color = Color(0xFF4CAF50)
                        )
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
                    Spacer(modifier = Modifier.height(16.dp))
                    DashboardActionCard(
                        title = if (isSpanish) "Horario de citas" else "Appointment schedule",
                        icon = Icons.Default.Schedule,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onNavigateToSchedule
                    )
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
