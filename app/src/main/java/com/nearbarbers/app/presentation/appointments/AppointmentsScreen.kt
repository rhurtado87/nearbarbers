package com.nearbarbers.app.presentation.appointments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.presentation.barber.BarberVerificationViewModel
import java.text.DateFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsScreen(
    onBack: () -> Unit,
    viewModel: AppointmentsViewModel = hiltViewModel(),
    verification: BarberVerificationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val verificationState by verification.uiState.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    var pendingDecision by remember { mutableStateOf<Pair<AppointmentItem, String>?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (spanish) "Citas" else "Appointments") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        },
        containerColor = Color(0xFF121212)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (verificationState.status != "APPROVED") {
                Text(
                    if (spanish) "Se necesita verificación administrativa para aprobar citas."
                    else "Administrator verification is required to approve appointments.",
                    color = Color.LightGray
                )
            }
            verificationState.error?.let {
                Text(it, color = Color(0xFFFF8A80))
                TextButton(onClick = verification::refresh) { Text(if (spanish) "Reintentar verificación" else "Retry verification") }
            }
            state.error?.let {
                Text(it, color = Color(0xFFFF8A80))
                TextButton(onClick = viewModel::refresh) { Text(if (spanish) "Reintentar" else "Retry") }
            }
            if (state.loading) CircularProgressIndicator()
            else if (state.appointments.isEmpty() && state.error == null) {
                Text(if (spanish) "No hay citas." else "No appointments yet.", color = Color.LightGray)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.appointments, key = { it.id }) { item ->
                        Card {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.client, fontWeight = FontWeight.Bold)
                                Text(item.service)
                                Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(item.startsAt.toDate()))
                                Text("${if (spanish) "Estado" else "Status"}: ${item.status}")
                                if (item.status == "PENDING") {
                                    Row {
                                        TextButton(
                                            enabled = !state.saving && !verificationState.loading && verificationState.error == null &&
                                                verificationState.status == "APPROVED",
                                            onClick = { pendingDecision = item to "APPROVED" }
                                        ) { Text(if (spanish) "Aprobar" else "Approve") }
                                        TextButton(enabled = !state.saving, onClick = { pendingDecision = item to "DECLINED" }) {
                                            Text(if (spanish) "Rechazar" else "Decline")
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
    pendingDecision?.let { (item, decision) ->
        AlertDialog(
            onDismissRequest = { pendingDecision = null },
            title = { Text(if (spanish) "Confirmar cita" else "Confirm appointment decision") },
            text = { Text("${item.client}: $decision") },
            confirmButton = {
                TextButton(onClick = { pendingDecision = null; viewModel.decide(item.id, decision) }) {
                    Text(if (spanish) "Confirmar" else "Confirm")
                }
            },
            dismissButton = { TextButton(onClick = { pendingDecision = null }) { Text(if (spanish) "Cancelar" else "Cancel") } }
        )
    }
}
