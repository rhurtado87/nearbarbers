package com.nearbarbers.app.presentation.barber

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nearbarbers.app.core.components.NearBarbersTopBar
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.language.AppLanguage
import java.util.Locale

@Composable
fun BarberListScreen(
    viewModel: BarberViewModel = hiltViewModel(),
    onBarberSelected: (Barber) -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isSpanish = LocalAppLanguage.current == AppLanguage.SPANISH

    Scaffold(
        topBar = {
            NearBarbersTopBar(
                title = if (isSpanish) "Buscar barberos" else "Find Barbers",
                subtitle = if (isSpanish) "Barberos trabajando hoy" else "Barbers working today",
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
            Column(modifier = Modifier.fillMaxSize()) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E1E1E))
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.onSearchQueryChange(it) },
                        placeholder = {
                            Text(
                                if (isSpanish) "Buscar nombre, ciudad o especialidad" else "Search name, city, or specialty",
                                color = Color(0xFF888888)
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = if (isSpanish) "Borrar búsqueda" else "Clear search", tint = Color.White)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF2A2A2A),
                            unfocusedContainerColor = Color(0xFF2A2A2A),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color(0xFF4CAF50)
                        )
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        if (isSpanish) "El estado de trabajo no indica citas disponibles."
                        else "Working status does not indicate available appointments.",
                        color = Color.LightGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFF4CAF50))
                        }
                    }

                    errorMessage != null -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = errorMessage ?: "Error",
                                color = Color(0xFFE74C3C)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Button(
                                onClick = { viewModel.retryLoadBarbers() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4CAF50)
                                )
                            ) {
                                Text(if (isSpanish) "Reintentar" else "Retry")
                            }
                        }
                    }

                    uiState.filteredBarbers.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                if (uiState.searchQuery.isNotBlank()) {
                                    if (isSpanish) "Ningún barbero trabajando coincide con tu búsqueda."
                                    else "No working barbers match your search."
                                } else {
                                    if (isSpanish) "No hay barberos trabajando en este momento."
                                    else "No barbers are working right now."
                                },
                                color = Color(0xFF888888)
                            )
                            if (uiState.searchQuery.isNotBlank()) {
                                TextButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                    Text(if (isSpanish) "Borrar búsqueda" else "Clear search")
                                }
                            }
                            TextButton(onClick = viewModel::retryLoadBarbers) {
                                Text(if (isSpanish) "Actualizar" else "Refresh")
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.filteredBarbers) { barber ->
                                BarberCard(
                                    barber = barber,
                                    isSelected = uiState.selectedBarber?.id == barber.id,
                                    isSpanish = isSpanish,
                                    onClick = {
                                        viewModel.selectBarber(barber)
                                        onBarberSelected(barber)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarberCard(
    barber: Barber,
    isSelected: Boolean,
    isSpanish: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF2D5016) else Color(0xFF1E1E1E)
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 8.dp else 4.dp
        ),
        border = if (isSelected) BorderStroke(2.dp, Color(0xFF4CAF50)) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = barber.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    if (barber.rating > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(5) { index ->
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = "Rating",
                                    tint = if (index < barber.rating.toInt()) Color(0xFFFFB74D) else Color(0xFF444444),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = String.format(Locale.getDefault(), "%.1f", barber.rating),
                                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFB0B0B0))
                            )
                        }
                    }
                }

                if (isSelected) {
                    Text(
                        text = "✓",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = Color(0xFF4CAF50)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (barber.specialty.isNotBlank()) {
                Text(
                    text = barber.specialty,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = Color(0xFFB0B0B0)
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (barber.city.isNotBlank()) {
                Text(barber.city, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2A2A2A), MaterialTheme.shapes.small)
                    .padding(8.dp)
            ) {
                Text(
                    text = if (isSpanish) "Trabajando hoy" else "Working today",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
