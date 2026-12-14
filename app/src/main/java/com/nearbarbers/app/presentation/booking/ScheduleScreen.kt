package com.nearbarbers.app.presentation.booking

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.firebase.functions.FirebaseFunctions
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(onBack: () -> Unit) {
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    val callable = remember { FirebaseFunctions.getInstance().getHttpsCallable("booking") }
    var days by remember { mutableStateOf(setOf<Int>()) }
    var start by remember { mutableStateOf("09:00") }
    var end by remember { mutableStateOf("17:00") }
    var zone by remember { mutableStateOf(ZoneId.systemDefault().id) }
    var loading by remember { mutableStateOf(true) }
    var ready by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(retry) {
        loading = true
        ready = false
        error = null
        callable.call(mapOf("operation" to "getSchedule"))
            .addOnSuccessListener { result ->
                try {
                    val data = requireNotNull(result.data as? Map<*, *>)
                    val schedule = data["schedule"] as? Map<*, *>
                    if (schedule != null) {
                        days = requireNotNull(schedule["days"] as? List<*>).map { requireNotNull(it as? Number).toInt() }.toSet()
                        start = requireNotNull(schedule["start"] as? String)
                        end = requireNotNull(schedule["end"] as? String)
                        zone = requireNotNull(schedule["timeZone"] as? String)
                    }
                    ready = true
                    loading = false
                } catch (e: IllegalArgumentException) {
                    Log.e("Schedule", "Invalid schedule", e)
                    error = "Invalid schedule data."
                    loading = false
                }
            }
            .addOnFailureListener {
                Log.e("Schedule", "Schedule load failed", it)
                error = it.localizedMessage ?: "Could not load your schedule."
                loading = false
            }
    }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(if (spanish) "Horario de citas" else "Appointment schedule") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } })
        },
        containerColor = Color(0xFF121212)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let {
                Text(it, color = Color(0xFFFF8A80))
                TextButton(onClick = { retry++ }) { Text(if (spanish) "Recargar horario" else "Reload schedule") }
            }
            Text(if (spanish) "El mismo horario se repite cada semana. Elige tus días y horas." else "The same hours repeat weekly on your selected days.", color = Color.White)
            val names = if (spanish) listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")
                else listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
            names.forEachIndexed { index, name ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, color = Color.White)
                    Switch(checked = days.contains(index + 1), enabled = !loading && ready,
                        onCheckedChange = { enabled ->
                            days = if (enabled) days + (index + 1) else days - (index + 1)
                            saved = false
                        })
                }
            }
            OutlinedTextField(start, { start = it; saved = false }, enabled = !loading && ready,
                label = { Text(if (spanish) "Inicio (24 h, HH:mm)" else "Start (24-hour HH:mm)") }, singleLine = true)
            OutlinedTextField(end, { end = it; saved = false }, enabled = !loading && ready,
                label = { Text(if (spanish) "Fin (24 h, HH:mm)" else "End (24-hour HH:mm)") }, singleLine = true)
            OutlinedTextField(zone, { zone = it; saved = false }, enabled = !loading && ready,
                label = { Text(if (spanish) "Zona horaria" else "Time zone") }, supportingText = { Text("America/New_York, America/Los_Angeles") }, singleLine = true)
            Text(if (spanish) "Las citas comienzan cada 30 minutos y requieren tu aprobación." else "Appointments start every 30 minutes and need your approval.", color = Color.LightGray)
            Text(if (spanish) "Cambiar el horario no cancela las citas existentes." else "Changing your schedule does not cancel existing appointments.", color = Color.LightGray)
            if (saved) Text(if (spanish) "Horario guardado." else "Schedule saved.", color = Color(0xFF81C784))
            Button(enabled = !loading && ready, onClick = {
                loading = true
                error = null
                saved = false
                callable.call(mapOf("operation" to "saveSchedule", "schedule" to mapOf(
                    "days" to days.sorted(), "start" to start.trim(), "end" to end.trim(), "timeZone" to zone.trim()
                ))).addOnSuccessListener { loading = false; saved = true }
                    .addOnFailureListener {
                        Log.e("Schedule", "Schedule save failed", it)
                        error = it.localizedMessage ?: "Could not save your schedule."
                        loading = false
                    }
            }) { Text(if (spanish) "Guardar horario" else "Save schedule") }
        }
    }
}
