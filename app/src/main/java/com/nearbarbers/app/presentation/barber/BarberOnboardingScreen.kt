package com.nearbarbers.app.presentation.barber

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.components.NearBarbersTopBar
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage

@Composable
fun BarberOnboardingScreen(
    onNavigateToHome: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onLogout: () -> Unit,
    onSkip: () -> Unit,
    viewModel: BarberVerificationViewModel = hiltViewModel()
) {
    var licenseNumber by remember { mutableStateOf("") }
    var credentialType by remember { mutableStateOf<String?>(null) }
    var hasInsurance by remember { mutableStateOf(false) }
    val isSpanish = LocalAppLanguage.current == AppLanguage.SPANISH
    val state by viewModel.uiState.collectAsState()
    var confirmResubmission by remember { mutableStateOf(false) }

    if (confirmResubmission) {
        AlertDialog(
            onDismissRequest = { confirmResubmission = false },
            title = { Text(if (isSpanish) "Enviar de nuevo" else "Submit again") },
            text = { Text(if (isSpanish) "Tu aprobación actual se revocará mientras se revisa la nueva solicitud." else "Your current approval will be revoked while the new request is reviewed.") },
            confirmButton = {
                TextButton(onClick = { confirmResubmission = false; viewModel.submit(licenseNumber, credentialType, hasInsurance) }) {
                    Text(if (isSpanish) "Enviar" else "Submit")
                }
            },
            dismissButton = { TextButton(onClick = { confirmResubmission = false }) { Text(if (isSpanish) "Cancelar" else "Cancel") } }
        )
    }

    Scaffold(
        topBar = {
            NearBarbersTopBar(
                title = "Barber Onboarding",
                subtitle = "Legal Requirements",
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
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Verify Your Business",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = if (isSpanish) "Puedes omitir este paso por ahora. Necesitas la verificación de un administrador antes de publicar disponibilidad o aceptar citas."
                    else "You can skip this step for now. Administrator verification is required before you can post availability or accept bookings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (state.loading) {
                        if (isSpanish) "Cargando estado..." else "Loading status..."
                    } else if (state.error != null && state.status == null) {
                        if (isSpanish) "No se pudo cargar el estado." else "Status could not be loaded."
                    } else {
                        when (state.status) {
                            "PENDING" -> if (isSpanish) "Solicitud pendiente de revisión." else "Request awaiting review."
                            "APPROVED" -> if (isSpanish) "Verificación aprobada." else "Verification approved."
                            "REJECTED" -> if (isSpanish) "Solicitud rechazada. Puedes enviar otra." else "Request rejected. You can submit again."
                            "REVOKED" -> if (isSpanish) "Verificación revocada. Puedes enviar otra solicitud." else "Verification revoked. You can submit again."
                            else -> if (isSpanish) "Aún no has enviado una solicitud." else "You have not submitted a request."
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFFB74D)
                )

                Spacer(modifier = Modifier.height(32.dp))

                // ✅ LICENSE SECTION
                Text(
                    text = if (isSpanish) "Credencial profesional" else "Professional credential",
                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(12.dp))
                listOf(
                    "CA_BARBER_LICENSE" to if (isSpanish) "Licencia de barbero de California" else "California barber license",
                    "NY_BARBER_LICENSE" to if (isSpanish) "Licencia de barbero de Nueva York" else "New York barber license",
                    "MX_CONOCER_CERTIFICATE" to if (isSpanish) "Certificado CONOCER de México" else "Mexico CONOCER certificate"
                ).forEach { (value, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = credentialType == value, onClick = { credentialType = value })
                        Text(label, color = Color.White)
                    }
                }
                Text(
                    if (isSpanish) "La revisión es manual. Un certificado CONOCER no equivale automáticamente a una licencia."
                    else "Review is manual. A CONOCER certificate is not automatically equivalent to a license.",
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = licenseNumber,
                    onValueChange = { licenseNumber = it },
                    label = { Text(if (credentialType == "MX_CONOCER_CERTIFICATE") {
                        if (isSpanish) "Número de certificado" else "Certificate number"
                    } else {
                        if (isSpanish) "Número de licencia" else "License number"
                    }) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF4CAF50),
                        unfocusedBorderColor = Color(0xFF333333)
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                // ✅ INSURANCE TOGGLE
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Liability Insurance", color = Color.White, fontWeight = FontWeight.Bold)
                            Text(
                                "I have active Public Liability Insurance",
                                color = Color.Gray,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Checkbox(
                            checked = hasInsurance,
                            onCheckedChange = { hasInsurance = it },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFF4CAF50))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        if (state.status == "APPROVED") confirmResubmission = true
                        else viewModel.submit(licenseNumber, credentialType, hasInsurance)
                    },
                    enabled = !state.loading && !state.saving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text(if (state.saving) {
                        if (isSpanish) "Enviando..." else "Submitting..."
                    } else if (isSpanish) "Enviar para verificación" else "Submit for Verification", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                state.error?.let {
                    Text(it, color = Color(0xFFFF8A80))
                    TextButton(onClick = viewModel::refresh) { Text(if (isSpanish) "Reintentar" else "Retry") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                    Text(if (isSpanish) "Omitir por ahora" else "Skip for now", color = Color.White)
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
