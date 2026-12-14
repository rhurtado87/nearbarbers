package com.nearbarbers.app.presentation.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.components.NearBarbersTopBar
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage
import java.math.BigDecimal

@Composable
fun AdminScreen(
    onLogout: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onNavigateToVerificationReview: () -> Unit,
    viewModel: AdminContentViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<AdminContentEntry?>(null) }
    var deleting by remember { mutableStateOf<AdminContentEntry?>(null) }

    LaunchedEffect(state.saveVersion) {
        if (state.saveVersion > 0) {
            editing = false
            deleting = null
        }
    }

    Scaffold(
        topBar = {
            NearBarbersTopBar(
                title = if (spanish) "Panel de administración" else "Admin dashboard",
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
    ) { padding ->
        Surface(modifier = Modifier.fillMaxSize().padding(padding), color = Color(0xFF121212)) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (spanish) "Gestionar contenido" else "Manage content",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Button(onClick = onNavigateToVerificationReview) {
                    Text(if (spanish) "Revisar docentes" else "Review teachers")
                }
                Text(
                    if (spanish) "Los productos son solo informativos; no se procesan compras."
                    else "Products are display-only; purchases are not processed.",
                    color = Color.LightGray,
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminContentType.entries.forEach { type ->
                        FilterChip(
                            selected = state.type == type,
                            enabled = !state.saving,
                            onClick = { viewModel.load(type) },
                            label = { Text(contentTypeLabel(type, spanish)) }
                        )
                    }
                }
                Button(
                    onClick = { selected = null; viewModel.clearError(); editing = true },
                    enabled = !state.loading && !state.saving
                ) {
                    Text(if (spanish) "Crear" else "Create")
                }
                if (state.error != null && !editing && deleting == null) {
                    Text(state.error ?: "", color = Color(0xFFFF8A80))
                    TextButton(onClick = { viewModel.load() }) { Text(if (spanish) "Reintentar" else "Retry") }
                }
                if (state.loading || state.saving) {
                    CircularProgressIndicator(color = Color(0xFF4CAF50))
                } else if (state.items.isEmpty() && state.error == null) {
                    Text(if (spanish) "No hay contenido." else "No content yet.", color = Color.LightGray)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.items, key = { it.id }) { item ->
                            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    Text(item.title, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (item.published) {
                                            if (spanish) "Publicado" else "Published"
                                        } else {
                                            if (spanish) "Borrador" else "Draft"
                                        },
                                        color = Color.LightGray
                                    )
                                    Row {
                                        TextButton(onClick = { selected = item; viewModel.clearError(); editing = true }) {
                                            Text(if (spanish) "Editar" else "Edit")
                                        }
                                        TextButton(onClick = { viewModel.publish(item) }) {
                                            Text(if (item.published) {
                                                if (spanish) "Ocultar" else "Unpublish"
                                            } else {
                                                if (spanish) "Publicar" else "Publish"
                                            })
                                        }
                                        TextButton(onClick = { viewModel.clearError(); deleting = item }) {
                                            Text(if (spanish) "Eliminar" else "Delete", color = Color(0xFFFF8A80))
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

    if (editing) {
        AdminContentEditor(
            type = state.type,
            item = selected,
            isSpanish = spanish,
            saving = state.saving,
            serverError = state.error,
            onDismiss = { if (!state.saving) editing = false },
            onSave = { content -> viewModel.save(state.type, selected?.id, content) }
        )
    }
    deleting?.let { item ->
        AlertDialog(
            onDismissRequest = { if (!state.saving) deleting = null },
            title = { Text(if (spanish) "Eliminar contenido" else "Delete content") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (spanish) "¿Eliminar «${item.title}»? Esta acción no se puede deshacer." else "Delete “${item.title}”? This cannot be undone.")
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = !state.saving, onClick = { viewModel.delete(item) }) {
                    Text(if (spanish) "Eliminar" else "Delete")
                }
            },
            dismissButton = {
                TextButton(enabled = !state.saving, onClick = { deleting = null }) {
                    Text(if (spanish) "Cancelar" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun AdminContentEditor(
    type: AdminContentType,
    item: AdminContentEntry?,
    isSpanish: Boolean,
    saving: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onSave: (Map<String, Any>) -> Unit
) {
    var title by rememberSaveable(item?.id, type) { mutableStateOf(item?.title ?: "") }
    var description by rememberSaveable(item?.id, type) { mutableStateOf(item?.description ?: "") }
    var imageUrl by rememberSaveable(item?.id, type) { mutableStateOf(item?.imageUrl ?: "") }
    var provider by rememberSaveable(item?.id, type) { mutableStateOf(item?.provider ?: "") }
    var location by rememberSaveable(item?.id, type) { mutableStateOf(item?.location ?: "") }
    var date by rememberSaveable(item?.id, type) { mutableStateOf(item?.date ?: "") }
    var actionUrl by rememberSaveable(item?.id, type) { mutableStateOf(item?.actionUrl ?: "") }
    var price by rememberSaveable(item?.id, type) {
        mutableStateOf(if (item == null) "" else BigDecimal.valueOf(item.priceMinor, 2).toPlainString())
    }
    var currency by rememberSaveable(item?.id, type) { mutableStateOf(item?.currency ?: "USD") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (item == null) {
            if (isSpanish) "Crear contenido" else "Create content"
        } else {
            if (isSpanish) "Editar contenido" else "Edit content"
        }) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(title, { title = it }, label = { Text(if (isSpanish) "Nombre" else "Title") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text(if (isSpanish) "Descripción" else "Description") })
                OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text(if (isSpanish) "Imagen HTTPS (opcional)" else "HTTPS image (optional)") })
                if (type == AdminContentType.EVENT) {
                    OutlinedTextField(provider, { provider = it }, label = { Text(if (isSpanish) "Organizador" else "Provider") })
                    OutlinedTextField(location, { location = it }, label = { Text(if (isSpanish) "Ubicación" else "Location") })
                    OutlinedTextField(date, { date = it }, label = { Text(if (isSpanish) "Fecha" else "Date") })
                    OutlinedTextField(actionUrl, { actionUrl = it }, label = { Text(if (isSpanish) "Enlace HTTPS (opcional)" else "HTTPS link (optional)") })
                } else {
                    OutlinedTextField(
                        price, { price = it }, label = { Text(if (isSpanish) "Precio" else "Price") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("USD", "MXN").forEach { code ->
                            FilterChip(selected = currency == code, onClick = { currency = code }, label = { Text(code) })
                        }
                    }
                }
                (validationError ?: serverError)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                try {
                    require(title.isNotBlank()) { if (isSpanish) "El nombre es obligatorio." else "Title is required." }
                    val content = if (type == AdminContentType.EVENT) {
                        mapOf(
                            "title" to title, "description" to description, "imageUrl" to imageUrl,
                            "providerName" to provider, "location" to location, "dateLabel" to date,
                            "actionUrl" to actionUrl
                        )
                    } else {
                        mapOf(
                            "name" to title, "description" to description, "imageUrl" to imageUrl,
                            "priceMinor" to parsePriceMinor(price), "currency" to currency
                        )
                    }
                    validationError = null
                    onSave(content)
                } catch (error: IllegalArgumentException) {
                    validationError = if (isSpanish && title.isNotBlank()) "Introduce un precio válido (hasta dos decimales)." else error.message
                }
            }) {
                Text(if (saving) {
                    if (isSpanish) "Guardando..." else "Saving..."
                } else {
                    if (isSpanish) "Guardar" else "Save"
                })
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(if (isSpanish) "Cancelar" else "Cancel") }
        }
    )
}

private fun contentTypeLabel(type: AdminContentType, spanish: Boolean): String = when (type) {
    AdminContentType.EVENT -> if (spanish) "Eventos" else "Events"
    AdminContentType.PRODUCT -> if (spanish) "Productos" else "Products"
}
