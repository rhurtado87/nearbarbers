package com.nearbarbers.app.presentation.barber

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerificationReviewScreen(onBack: () -> Unit, viewModel: VerificationReviewViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    val uriHandler = LocalUriHandler.current
    var pendingDecision by remember { mutableStateOf<Pair<VerificationRequest, String>?>(null) }
    var lookupError by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (spanish) "Verificación de barberos" else "Barber verification") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        },
        containerColor = Color(0xFF121212)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (spanish) "Comprueba la credencial, la identidad y la declaración de seguro antes de decidir. La revisión es manual."
                else "Check the credential, identity, and insurance declaration before deciding. Review is manual.",
                color = Color.LightGray
            )
            state.error?.let {
                Text(it, color = Color(0xFFFF8A80))
                TextButton(onClick = viewModel::refresh) { Text(if (spanish) "Reintentar" else "Retry") }
            }
            if (lookupError) {
                Text(if (spanish) "No se pudo abrir la consulta oficial." else "Could not open the official lookup.", color = Color(0xFFFF8A80))
            }
            if (state.loading) CircularProgressIndicator()
            else if (state.requests.isEmpty() && state.error == null) {
                Text(if (spanish) "No hay solicitudes." else "No requests yet.", color = Color.LightGray)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.requests, key = { it.barberId }) { request ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                val credentialLabel = when (request.credentialType) {
                                    "CA_BARBER_LICENSE" -> if (spanish) "Licencia de California" else "California license"
                                    "NY_BARBER_LICENSE" -> if (spanish) "Licencia de Nueva York" else "New York license"
                                    "MX_CONOCER_CERTIFICATE" -> if (spanish) "Certificado CONOCER de México" else "Mexico CONOCER certificate"
                                    else -> if (spanish) "No especificada (solicitud anterior)" else "Not specified (older request)"
                                }
                                val lookupUrl = when (request.credentialType) {
                                    "CA_BARBER_LICENSE" -> "https://search.dca.ca.gov/"
                                    "NY_BARBER_LICENSE" -> "https://data.ny.gov/Economic-Development/Active-Appearance-Enhancement-and-Barber-Individua/ucu3-8265"
                                    "MX_CONOCER_CERTIFICATE" -> "https://conocer.gob.mx/registro-nacional-personas-competencias-certificadas/"
                                    else -> null
                                }
                                Text("ID: ${request.barberId}")
                                Text("${if (spanish) "Credencial" else "Credential"}: $credentialLabel")
                                Text("${if (spanish) "Número" else "Number"}: ${request.license}")
                                if (request.credentialType == "MX_CONOCER_CERTIFICATE") {
                                    Text(if (spanish) "El certificado no equivale automáticamente a una licencia." else "A certificate is not automatically equivalent to a license.")
                                }
                                if (lookupUrl != null) {
                                    TextButton(onClick = {
                                        try {
                                            uriHandler.openUri(lookupUrl)
                                            lookupError = false
                                        } catch (error: IllegalArgumentException) {
                                            lookupError = true
                                        }
                                    }) {
                                        Text(if (spanish) "Abrir consulta oficial" else "Open official lookup")
                                    }
                                }
                                Text(
                                    if (request.hasInsurance) {
                                        if (spanish) "Seguro: declarado activo" else "Insurance: declared active"
                                    } else {
                                        if (spanish) "Seguro: no declarado activo" else "Insurance: not declared active"
                                    }
                                )
                                Text("${if (spanish) "Estado" else "Status"}: ${request.status}")
                                Row {
                                    if (request.status == "PENDING") {
                                        TextButton(enabled = !state.saving, onClick = { pendingDecision = request to "APPROVED" }) {
                                            Text(if (spanish) "Aprobar" else "Approve")
                                        }
                                        TextButton(enabled = !state.saving, onClick = { pendingDecision = request to "REJECTED" }) {
                                            Text(if (spanish) "Rechazar" else "Reject")
                                        }
                                    } else if (request.status == "APPROVED") {
                                        TextButton(enabled = !state.saving, onClick = { pendingDecision = request to "REVOKED" }) {
                                            Text(if (spanish) "Revocar" else "Revoke")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    pendingDecision?.let { (request, decision) ->
        AlertDialog(
            onDismissRequest = { pendingDecision = null },
            title = { Text(if (spanish) "Confirmar decisión" else "Confirm decision") },
            text = { Text("${request.barberId}: $decision") },
            confirmButton = {
                TextButton(onClick = { pendingDecision = null; viewModel.decide(request, decision) }) {
                    Text(if (spanish) "Confirmar" else "Confirm")
                }
            },
            dismissButton = { TextButton(onClick = { pendingDecision = null }) { Text(if (spanish) "Cancelar" else "Cancel") } }
        )
    }
}
