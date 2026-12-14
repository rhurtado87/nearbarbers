package com.nearbarbers.app.presentation.favorites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.language.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    state: FavoritesState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (Barber, FavoriteKind) -> Unit,
    onAlertsChanged: (Favorite, Boolean) -> Unit,
    onRemove: (Favorite) -> Unit
) {
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (spanish) "Favoritos" else "Favorites") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (spanish) "Volver" else "Back")
                }
            }
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            when {
                state.error -> {
                    Text(if (spanish) "No se pudieron cargar tus favoritos." else "Couldn't load your favorites.")
                    TextButton(onClick = onRetry) { Text(if (spanish) "Reintentar" else "Retry") }
                }
                !state.loaded -> CircularProgressIndicator()
                state.favorites.isEmpty() -> Text(if (spanish) "Aún no tienes favoritos." else "You haven't saved any favorites yet.")
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.favorites, key = { it.id }) { favorite ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                val barber = favorite.barber
                                Column(Modifier.fillMaxWidth().clickable(enabled = barber != null) {
                                    if (barber != null) onOpen(barber, favorite.kind)
                                }) {
                                    Text(
                                        barber?.name ?: if (favorite.profileError) {
                                            if (spanish) "No se pudo cargar el perfil" else "Couldn't load profile"
                                        } else {
                                            if (spanish) "Perfil no disponible" else "Profile unavailable"
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    val kind = when (favorite.kind) {
                                        FavoriteKind.BARBER -> if (spanish) "Barbero" else "Barber"
                                        FavoriteKind.TEACHER -> if (spanish) "Profesor" else "Teacher"
                                    }
                                    val available = barber?.let {
                                        if (favorite.kind == FavoriteKind.BARBER) it.isWorkingToday else it.isTeachingToday
                                    }
                                    Text("$kind • " + when (available) {
                                        true -> if (spanish) "Disponible hoy" else "In today"
                                        false -> if (spanish) "No disponible hoy" else "Not in today"
                                        null -> if (spanish) "Estado desconocido" else "Status unknown"
                                    })
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (spanish) "Avisarme cuando esté disponible" else "Notify me when in today", Modifier.weight(1f))
                                    Switch(
                                        checked = favorite.alertsEnabled,
                                        onCheckedChange = { onAlertsChanged(favorite, it) },
                                        enabled = favorite.id !in state.busy
                                    )
                                }
                                Row {
                                    TextButton(
                                        onClick = { onRemove(favorite) },
                                        enabled = favorite.id !in state.busy
                                    ) { Text(if (spanish) "Eliminar" else "Remove") }
                                    Spacer(Modifier.width(4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
