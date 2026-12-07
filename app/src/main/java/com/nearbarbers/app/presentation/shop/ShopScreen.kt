package com.nearbarbers.app.presentation.shop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearbarbers.app.core.components.NearBarbersTopBar
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage

@Composable
fun ShopScreen(
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onLogout: () -> Unit,
    viewModel: ShopViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val isSpanish = LocalAppLanguage.current == AppLanguage.SPANISH
    Scaffold(
        topBar = {
            NearBarbersTopBar(
                title = if (isSpanish) "Tienda" else "Shop",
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
        Surface(modifier = Modifier.fillMaxSize().padding(paddingValues), color = Color(0xFF121212)) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Text(
                    if (isSpanish) "Catálogo de productos" else "Product catalog",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    if (isSpanish) "Solo consulta; no se pueden realizar compras." else "Browse only; purchases are not available.",
                    color = Color.LightGray,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                when (val current = state) {
                    ShopUiState.Loading -> CircularProgressIndicator(color = Color(0xFF4CAF50))
                    ShopUiState.Error -> {
                        Text(if (isSpanish) "No se pudo cargar el catálogo." else "Could not load the catalog.", color = Color.White)
                        Button(onClick = viewModel::refresh) { Text(if (isSpanish) "Reintentar" else "Retry") }
                    }
                    is ShopUiState.Loaded -> {
                        if (current.products.isEmpty()) {
                            Text(if (isSpanish) "No hay productos publicados." else "No products have been published.", color = Color.LightGray)
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(155.dp),
                                contentPadding = PaddingValues(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(current.products, key = { it.id }) { product ->
                                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                            if (product.imageUrl.isNotEmpty()) {
                                                AsyncImage(
                                                    model = product.imageUrl,
                                                    contentDescription = null,
                                                    modifier = Modifier.fillMaxWidth().height(100.dp),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                            Text(product.name, color = Color.White, fontWeight = FontWeight.Bold)
                                            if (product.description.isNotBlank()) Text(product.description, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                            Text(product.displayPrice, color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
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
