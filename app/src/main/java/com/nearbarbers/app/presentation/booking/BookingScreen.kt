package com.nearbarbers.app.presentation.booking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingScreen(
    barberId: String,
    onBack: () -> Unit,
    onAppointments: () -> Unit,
    viewModel: BookingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    LaunchedEffect(barberId) { viewModel.load(barberId) }
    Scaffold(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f).padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp)),
        topBar = {
            TopAppBar(
                title = { Text(if (spanish) "Solicitar cita" else "Request appointment") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        },
        containerColor = Color(0xFF121212)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text(it, color = Color(0xFFFF8A80))
                TextButton(onClick = { viewModel.load(barberId) }) { Text(if (spanish) "Reintentar" else "Retry") }
            }
            if (state.requested) {
                Text(if (spanish) "Solicitud enviada. Espera la aprobación del barbero." else "Request sent. Waiting for the barber's approval.", color = Color.White)
                Button(onClick = onAppointments) { Text(if (spanish) "Mis citas" else "My appointments") }
            } else {
                Text(state.name, style = MaterialTheme.typography.headlineSmall, color = Color.White)
                if (!state.loading && state.error == null && state.zone == null) {
                    Text(if (spanish) "Este barbero aún no ha configurado su horario." else "This barber has not set a schedule yet.", color = Color.LightGray)
                } else if (!state.loading && state.error == null && state.services.isEmpty()) {
                    Text(if (spanish) "Este barbero aún no tiene servicios." else "This barber has not added services yet.", color = Color.LightGray)
                }
                if (state.zone != null) {
                    Text(if (spanish) "Elige un servicio" else "Choose a service", color = Color.White)
                    state.services.forEachIndexed { index, service ->
                        FilterChip(
                            selected = state.selectedService == index,
                            enabled = !state.loading,
                            onClick = { viewModel.selectService(index) },
                            label = { Text("${service.name} · ${service.durationMinutes} min · $${"%.2f".format(service.price)}") }
                        )
                    }
                    if (state.selectedService != null) {
                        val zone = ZoneId.of(state.zone)
                        Text("${if (spanish) "Zona horaria" else "Time zone"}: ${state.zone}", color = Color.LightGray)
                        Text(if (spanish) "Elige un día" else "Choose a day", color = Color.White)
                        val dates = (0 until 30).map { LocalDate.now(zone).plusDays(it.toLong()) }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(dates) { date ->
                                FilterChip(selected = date == state.date, enabled = !state.loading,
                                    onClick = { viewModel.selectDate(date) },
                                    label = { Text(date.format(DateTimeFormatter.ofPattern("MMM d"))) })
                            }
                        }
                        if (state.date != null && !state.loading && state.slots.isEmpty() && state.error == null) {
                            Text(if (spanish) "No hay horas disponibles." else "No available times.", color = Color.LightGray)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.slots) { slot ->
                                val label = Instant.ofEpochMilli(slot).atZone(zone)
                                    .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)) +
                                    " (${Instant.ofEpochMilli(slot).atZone(zone).offset.id})"
                                FilterChip(selected = slot == state.selectedSlot, enabled = !state.loading,
                                    onClick = { viewModel.selectSlot(slot) }, label = { Text(label) })
                            }
                        }
                        if (state.selectedSlot != null) {
                            Text(if (spanish) "La cita requiere aprobación. No se cobra en la aplicación." else "The barber must approve. No payment is taken in the app.", color = Color.LightGray)
                            Text(
                                if (spanish) "Los recordatorios por correo y mensaje de texto aún no están disponibles. No se enviará ningún recordatorio."
                                else "Email and text reminders are not available yet. No reminders will be sent.",
                                color = Color.LightGray
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = false, onCheckedChange = null, enabled = false)
                                Text(if (spanish) "Recordatorio por correo" else "Email reminder", color = Color.Gray)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = false, onCheckedChange = null, enabled = false)
                                Text(if (spanish) "Recordatorio por mensaje de texto" else "Text reminder", color = Color.Gray)
                            }
                            Button(onClick = viewModel::request, enabled = !state.loading) {
                                Text(if (spanish) "Enviar solicitud" else "Send request")
                            }
                        }
                        }
                    }
                }
            }
        }
}
