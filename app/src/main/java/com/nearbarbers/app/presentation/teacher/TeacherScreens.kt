package com.nearbarbers.app.presentation.teacher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherDashboardScreen(onBack: () -> Unit, viewModel: TeacherViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    var country by remember { mutableStateOf("US") }
    var license by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<TeacherClass?>(null) }
    var deleting by remember { mutableStateOf<TeacherClass?>(null) }

    LaunchedEffect(state.saveVersion) {
        if (state.saveVersion > 0) { editing = false; deleting = null }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (spanish) "Panel de docente" else "Teacher dashboard") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        },
        containerColor = Color(0xFF121212)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (spanish) "La verificación de docente es necesaria para publicar clases. No es necesaria para trabajar como barbero."
                else "Teacher approval is required to publish classes. Barber work does not require approval.",
                color = Color.LightGray
            )
            state.error?.let {
                Text(it, color = Color(0xFFFF8A80))
                TextButton(onClick = viewModel::refresh) { Text(if (spanish) "Reintentar" else "Retry") }
            }
            if (state.loading) {
                CircularProgressIndicator()
            } else when (state.status) {
                null, "REJECTED" -> {
                    if (state.status == "REJECTED") Text(if (spanish) "Solicitud rechazada. Puedes volver a solicitar." else "Request rejected. You can apply again.", color = Color.White)
                    Text(if (spanish) "País donde enseñas" else "Country where you teach", color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("US" to "USA", "MX" to "México").forEach { (value, label) ->
                            FilterChip(selected = country == value, onClick = { country = value }, label = { Text(label) })
                        }
                    }
                    if (country == "MX") {
                        OutlinedTextField(
                            value = license, onValueChange = { license = it },
                            label = { Text(if (spanish) "Número de licencia docente" else "Teaching license number") }
                        )
                    }
                    Button(enabled = !state.saving && state.error == null, onClick = { viewModel.apply(country, license) }) {
                        Text(if (spanish) "Solicitar verificación" else "Apply for verification")
                    }
                }
                "PENDING" -> {
                    Text(if (spanish) "Solicitud pendiente de revisión." else "Your application is awaiting review.", color = Color.White)
                    TextButton(onClick = viewModel::refresh) { Text(if (spanish) "Actualizar estado" else "Refresh status") }
                }
                "APPROVED" -> {
                    Text(if (spanish) "Aprobado para enseñar: ${state.country}" else "Approved to teach: ${state.country}", color = Color.White)
                    Button(enabled = !state.saving, onClick = { selected = null; editing = true }) {
                        Text(if (spanish) "Crear clase" else "Create class")
                    }
                    if (state.classes.isEmpty()) Text(if (spanish) "No hay clases." else "No classes yet.", color = Color.LightGray)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.classes, key = { it.id }) { item ->
                            Card {
                                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                                    Text(if (item.published) { if (spanish) "Publicada" else "Published" } else { if (spanish) "Borrador" else "Draft" })
                                    Row {
                                        TextButton(enabled = !state.saving, onClick = { selected = item; editing = true }) { Text(if (spanish) "Editar" else "Edit") }
                                        TextButton(enabled = !state.saving, onClick = { viewModel.publish(item) }) {
                                            Text(if (item.published) { if (spanish) "Ocultar" else "Unpublish" } else { if (spanish) "Publicar" else "Publish" })
                                        }
                                        TextButton(enabled = !state.saving, onClick = { deleting = item }) { Text(if (spanish) "Eliminar" else "Delete") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (editing) {
        TeacherClassEditor(
            item = selected, spanish = spanish, saving = state.saving, error = state.error,
            onDismiss = { if (!state.saving) editing = false },
            onSave = { title, description, provider, location, date, url ->
                viewModel.saveClass(selected, title, description, provider, location, date, url)
            }
        )
    }
    deleting?.let { item ->
        AlertDialog(
            onDismissRequest = { if (!state.saving) deleting = null },
            title = { Text(if (spanish) "Eliminar clase" else "Delete class") },
            text = {
                Column {
                    Text(item.title)
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(enabled = !state.saving, onClick = { viewModel.delete(item) }) { Text(if (spanish) "Eliminar" else "Delete") } },
            dismissButton = { TextButton(enabled = !state.saving, onClick = { deleting = null }) { Text(if (spanish) "Cancelar" else "Cancel") } }
        )
    }
}

@Composable
private fun TeacherClassEditor(
    item: TeacherClass?, spanish: Boolean, saving: Boolean, error: String?,
    onDismiss: () -> Unit, onSave: (String, String, String, String, String, String) -> Unit
) {
    var title by remember(item) { mutableStateOf(item?.title ?: "") }
    var description by remember(item) { mutableStateOf(item?.description ?: "") }
    var provider by remember(item) { mutableStateOf(item?.providerName ?: "") }
    var location by remember(item) { mutableStateOf(item?.location ?: "") }
    var date by remember(item) { mutableStateOf(item?.dateLabel ?: "") }
    var url by remember(item) { mutableStateOf(item?.actionUrl ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (spanish) "Clase" else "Class") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text(if (spanish) "Título" else "Title") })
                OutlinedTextField(description, { description = it }, label = { Text(if (spanish) "Descripción" else "Description") })
                OutlinedTextField(provider, { provider = it }, label = { Text(if (spanish) "Docente / proveedor" else "Teacher / provider") })
                OutlinedTextField(location, { location = it }, label = { Text(if (spanish) "Ubicación" else "Location") })
                OutlinedTextField(date, { date = it }, label = { Text(if (spanish) "Fecha" else "Date") })
                OutlinedTextField(url, { url = it }, label = { Text(if (spanish) "Enlace HTTPS (opcional)" else "HTTPS link (optional)") })
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(enabled = !saving, onClick = { onSave(title, description, provider, location, date, url) }) { Text(if (spanish) "Guardar" else "Save") } },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text(if (spanish) "Cancelar" else "Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherReviewScreen(onBack: () -> Unit, viewModel: TeacherReviewViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    var decision by remember { mutableStateOf<Pair<TeacherRequest, String>?>(null) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (spanish) "Verificación de docentes" else "Teacher verification") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
            )
        }, containerColor = Color(0xFF121212)
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (spanish) "Comprueba la identidad y, para México, la licencia docente antes de aprobar." else "Check identity and, for Mexico, the teaching license before approving.", color = Color.LightGray)
            state.error?.let {
                Text(it, color = Color(0xFFFF8A80))
                TextButton(onClick = viewModel::refresh) { Text(if (spanish) "Reintentar" else "Retry") }
            }
            if (state.loading) CircularProgressIndicator()
            else if (state.requests.isEmpty() && state.error == null) Text(if (spanish) "No hay solicitudes." else "No requests yet.", color = Color.LightGray)
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.requests, key = { it.id }) { request ->
                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text("ID: ${request.id}")
                            Text("${if (spanish) "País" else "Country"}: ${request.country}")
                            if (request.country == "MX") Text("${if (spanish) "Licencia" else "License"}: ${request.license}")
                            Text("${if (spanish) "Estado" else "Status"}: ${request.status}")
                            if (request.status == "PENDING") Row {
                                TextButton(enabled = !state.saving, onClick = { decision = request to "APPROVED" }) { Text(if (spanish) "Aprobar" else "Approve") }
                                TextButton(enabled = !state.saving, onClick = { decision = request to "REJECTED" }) { Text(if (spanish) "Rechazar" else "Reject") }
                            }
                        }
                    }
                }
            }
        }
    }
    decision?.let { (request, value) ->
        AlertDialog(
            onDismissRequest = { decision = null },
            title = { Text(if (spanish) "Confirmar decisión" else "Confirm decision") },
            text = { Text("${request.id}: $value") },
            confirmButton = { TextButton(onClick = { decision = null; viewModel.decide(request, value) }) { Text(if (spanish) "Confirmar" else "Confirm") } },
            dismissButton = { TextButton(onClick = { decision = null }) { Text(if (spanish) "Cancelar" else "Cancel") } }
        )
    }
}
