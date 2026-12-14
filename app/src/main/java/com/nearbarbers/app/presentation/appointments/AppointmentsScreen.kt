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
import java.text.DateFormat
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsScreen(
    onBack: () -> Unit,
    isClient: Boolean = false,
    viewModel: AppointmentsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    var pendingDecision by remember { mutableStateOf<Pair<AppointmentItem, String>?>(null) }
    LaunchedEffect(isClient) { viewModel.activate(isClient) }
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
                                Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(item.startsAt.toDate()) +
                                    " (${TimeZone.getDefault().id})")
                                val status = when (item.status) {
                                    "PENDING" -> if (spanish) "Pendiente de aprobación" else "Pending approval"
                                    "APPROVED" -> if (spanish) "Confirmada" else "Confirmed"
                                    "DECLINED" -> if (spanish) "Rechazada" else "Declined"
                                    "CANCELLED" -> if (spanish) "Cancelada" else "Cancelled"
                                    else -> if (spanish) "Completada" else "Completed"
                                }
                                Text("${if (spanish) "Estado" else "Status"}: $status")
                                if (!isClient && item.status == "PENDING") {
                                    Row {
                                        TextButton(
                                            enabled = !state.saving,
                                            onClick = { pendingDecision = item to "APPROVED" }
                                        ) { Text(if (spanish) "Aprobar" else "Approve") }
                                        TextButton(enabled = !state.saving, onClick = { pendingDecision = item to "DECLINED" }) {
                                            Text(if (spanish) "Rechazar" else "Decline")
                                        }
                                        if (isClient && item.status in setOf("PENDING", "APPROVED")) {
                                            TextButton(enabled = !state.saving, onClick = { pendingDecision = item to "CANCELLED" }) {
                                                Text(if (spanish) "Cancelar cita" else "Cancel appointment")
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
    }
    pendingDecision?.let { (item, decision) ->
        AlertDialog(
            onDismissRequest = { pendingDecision = null },
            title = { Text(if (spanish) "Confirmar cita" else "Confirm appointment decision") },
            text = { Text("${item.client}: $decision") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDecision = null
                    if (decision == "CANCELLED") viewModel.cancel(item.id) else viewModel.decide(item.id, decision)
                }) {
                    Text(if (spanish) "Confirmar" else "Confirm")
                }
            },
            dismissButton = { TextButton(onClick = { pendingDecision = null }) { Text(if (spanish) "Cancelar" else "Cancel") } }
        )
    }
}
