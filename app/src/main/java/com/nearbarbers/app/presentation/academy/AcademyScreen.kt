package com.nearbarbers.app.presentation.academy

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearbarbers.app.R
import com.nearbarbers.app.core.components.NearBarbersTopBar
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage
import com.nearbarbers.app.domain.barber.Barber

private val AcademyGreen = Color(0xFF30E577)
private val AcademyBackground = Color(0xFF080B09)
private val AcademyCardColor = Color(0xFF171B19)

@Composable
fun AcademyScreen(
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onViewTeacherProfile: (Barber) -> Unit,
    onLogout: () -> Unit,
    viewModel: AcademyViewModel = hiltViewModel()
) {
    val isSpanish = LocalAppLanguage.current == AppLanguage.SPANISH
    val uiState by viewModel.uiState.collectAsState()
    val loadingTeacherProfile by viewModel.loadingTeacherProfile.collectAsState()
    var selectedType by rememberSaveable { mutableStateOf("ALL") }
    var search by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            NearBarbersTopBar(
                title = "NearBarber Academy",
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToProfile = onNavigateToProfile,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToShop = onNavigateToShop,
                onNavigateToAcademy = onNavigateToAcademy,
                onLogout = onLogout
            )
        },
        bottomBar = {
            AcademyNavigation(
                isSpanish = isSpanish,
                onNavigateToDashboard = onNavigateToDashboard,
                onNavigateToHome = onNavigateToHome,
                onNavigateToAcademy = onNavigateToAcademy,
                onNavigateToShop = onNavigateToShop,
                onNavigateToProfile = onNavigateToProfile
            )
        }
    ) { paddingValues ->
        Surface(modifier = Modifier.fillMaxSize().padding(paddingValues), color = AcademyBackground) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 155.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AcademyHero(isSpanish)
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AcademyCategories(selectedType, isSpanish) { selectedType = it }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(if (isSpanish) "Buscar escuelas, cursos o eventos" else "Search schools, courses or events") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = if (isSpanish) "Borrar búsqueda" else "Clear search")
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = AcademyCardColor,
                            unfocusedContainerColor = AcademyCardColor,
                            focusedBorderColor = AcademyGreen,
                            unfocusedBorderColor = AcademyGreen.copy(alpha = 0.6f),
                            focusedLeadingIconColor = AcademyGreen,
                            unfocusedLeadingIconColor = AcademyGreen,
                            focusedPlaceholderColor = Color.LightGray,
                            unfocusedPlaceholderColor = Color.LightGray
                        )
                    )
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(
                            if (isSpanish) "Comunidad Academy" else "Academy community",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isSpanish) "Escuelas, cursos y eventos para aprender y crecer."
                            else "Schools, courses and events to help you learn and grow.",
                            color = Color.LightGray,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                when (val state = uiState) {
                    AcademyUiState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AcademyGreen)
                        }
                    }
                    AcademyUiState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                if (isSpanish) "No se pudo cargar la academia. Comprueba tu conexión e inténtalo de nuevo."
                                else "Could not load the academy. Check your connection and try again.",
                                color = Color.White
                            )
                            Button(
                                onClick = viewModel::refresh,
                                colors = ButtonDefaults.buttonColors(containerColor = AcademyGreen, contentColor = Color.Black)
                            ) {
                                Text(if (isSpanish) "Reintentar" else "Retry")
                            }
                        }
                    }
                    is AcademyUiState.Loaded -> {
                        val filtered = filterAcademyItems(state.items, selectedType, search)
                        if (filtered.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    text = if (isSpanish) "No hay contenido publicado que coincida con tu búsqueda."
                                    else "No published content matches your search.",
                                    modifier = Modifier.padding(vertical = 16.dp),
                                    color = Color.LightGray
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { item ->
                                AcademyCard(item, isSpanish, loadingTeacherProfile, onViewTeacher = {
                                    item.teacherId?.let { teacherId ->
                                        viewModel.openTeacherProfile(teacherId) { result ->
                                            result.onSuccess(onViewTeacherProfile).onFailure {
                                                Toast.makeText(
                                                    context,
                                                    if (isSpanish) "No se pudo cargar el perfil del docente." else "Could not load the teacher's profile.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                }, onOpen = {
                                    val message = if (isSpanish) "No se pudo abrir el enlace." else "Could not open the link."
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.actionUrl)))
                                    } catch (error: ActivityNotFoundException) {
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                    } catch (error: SecurityException) {
                                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                    }
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AcademyHero(isSpanish: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF102E1D), Color(0xFF101311), Color(0xFF14512C))))
            .border(1.dp, AcademyGreen.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("NearBarbers", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.clip(RoundedCornerShape(50)).background(AcademyGreen).padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.School, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                Text("ACADEMY", color = Color.Black, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                if (isSpanish) "Aprende. Capacítate. Crece." else "Learn. Train. Grow.",
                color = Color.White,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (isSpanish) "Conecta con escuelas, cursos y eventos." else "Discover schools, courses and events.",
                color = Color.LightGray,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Image(
            painter = painterResource(R.drawable.app_logo_nb),
            contentDescription = null,
            modifier = Modifier.size(100.dp).clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun AcademyCategories(selected: String, isSpanish: Boolean, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("ALL", "SCHOOL", "COURSE", "EVENT").forEach { type ->
            FilterChip(
                selected = selected == type,
                onClick = { onSelect(type) },
                label = { Text(academyTypeLabel(type, isSpanish)) },
                leadingIcon = {
                    Icon(
                        if (type == "ALL") Icons.Default.Dashboard else academyTypeIcon(type),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = AcademyCardColor,
                    labelColor = Color.White,
                    iconColor = Color.LightGray,
                    selectedContainerColor = Color(0xFF153A24),
                    selectedLabelColor = AcademyGreen,
                    selectedLeadingIconColor = AcademyGreen
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected == type,
                    borderColor = Color.Gray,
                    selectedBorderColor = AcademyGreen
                )
            )
        }
    }
}

@Composable
private fun AcademyCard(
    item: AcademyItem,
    isSpanish: Boolean,
    loadingTeacherProfile: Boolean,
    onViewTeacher: () -> Unit,
    onOpen: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFF515A53)),
        colors = CardDefaults.cardColors(containerColor = AcademyCardColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier.size(68.dp).border(2.dp, AcademyGreen, CircleShape).clip(CircleShape)
                    .background(Color(0xFF143D24)),
                contentAlignment = Alignment.Center
            ) {
                if (item.imageUrl.isNotEmpty()) {
                    AsyncImage(model = item.imageUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(academyTypeIcon(item.type), contentDescription = null, tint = AcademyGreen, modifier = Modifier.size(32.dp))
                }
            }
            Text(item.title, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                academyTypeLabel(item.type, isSpanish),
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF17482B)).padding(horizontal = 8.dp, vertical = 2.dp),
                color = AcademyGreen,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            if (item.providerName.isNotBlank()) Text(item.providerName, color = Color.White, style = MaterialTheme.typography.bodySmall)
            if (item.description.isNotBlank()) Text(item.description, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
            if (item.location.isNotBlank()) AcademyMetadata(Icons.Default.LocationOn, item.location)
            if (item.dateLabel.isNotBlank()) AcademyMetadata(Icons.Default.Event, item.dateLabel)
            if (item.teacherId != null) {
                OutlinedButton(
                    onClick = onViewTeacher,
                    enabled = !loadingTeacherProfile,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, AcademyGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AcademyGreen),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text(if (isSpanish) "Ver docente" else "View teacher", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (item.actionUrl.isNotEmpty()) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, AcademyGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AcademyGreen),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Text(if (isSpanish) "Más información" else "Learn more", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun AcademyMetadata(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = AcademyGreen, modifier = Modifier.size(16.dp))
        Text(text, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun AcademyNavigation(
    isSpanish: Boolean,
    onNavigateToDashboard: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    NavigationBar(containerColor = Color.Black) {
        val colors = NavigationBarItemDefaults.colors(
            selectedIconColor = AcademyGreen,
            selectedTextColor = AcademyGreen,
            indicatorColor = Color(0xFF143D24),
            unselectedIconColor = Color.White,
            unselectedTextColor = Color.White
        )
        NavigationBarItem(selected = false, onClick = onNavigateToDashboard, icon = { Icon(Icons.Default.Home, null) }, label = { Text(if (isSpanish) "Inicio" else "Home") }, colors = colors)
        NavigationBarItem(selected = false, onClick = onNavigateToHome, icon = { Icon(Icons.Default.Search, null) }, label = { Text(if (isSpanish) "Barberos" else "Barbers") }, colors = colors)
        NavigationBarItem(selected = true, onClick = onNavigateToAcademy, icon = { Icon(Icons.Default.School, null) }, label = { Text("Academy") }, colors = colors)
        NavigationBarItem(selected = false, onClick = onNavigateToShop, icon = { Icon(Icons.Default.ShoppingCart, null) }, label = { Text(if (isSpanish) "Tienda" else "Shop") }, colors = colors)
        NavigationBarItem(selected = false, onClick = onNavigateToProfile, icon = { Icon(Icons.Default.Person, null) }, label = { Text(if (isSpanish) "Perfil" else "Profile") }, colors = colors)
    }
}

private fun academyTypeIcon(type: String): ImageVector = when (type) {
    "SCHOOL" -> Icons.Default.School
    "EVENT" -> Icons.Default.Event
    else -> Icons.AutoMirrored.Filled.MenuBook
}

private fun academyTypeLabel(type: String, isSpanish: Boolean): String = when (type) {
    "SCHOOL" -> if (isSpanish) "Escuelas" else "Schools"
    "COURSE" -> if (isSpanish) "Cursos" else "Courses"
    "EVENT" -> if (isSpanish) "Eventos" else "Events"
    else -> if (isSpanish) "Todo" else "All"
}
