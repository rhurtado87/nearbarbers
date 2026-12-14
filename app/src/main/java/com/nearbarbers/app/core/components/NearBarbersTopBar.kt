package com.nearbarbers.app.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp
import com.nearbarbers.app.presentation.messages.LocalMessageNavigation
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage

val LocalSettingsNavigation = staticCompositionLocalOf<(() -> Unit)?> { null }
val LocalFavoritesNavigation = staticCompositionLocalOf<(() -> Unit)?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearBarbersTopBar(
    title: String,
    subtitle: String? = null,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit,
    onNavigateToAcademy: () -> Unit,
    onLogout: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val messages = LocalMessageNavigation.current
    val openSettings = LocalSettingsNavigation.current
    val openFavorites = LocalFavoritesNavigation.current
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH

    TopAppBar(
        navigationIcon = {
            if (onNavigateBack != null) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }
        },
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFFB0B0B0)
                        )
                    )
                }
            }
        },
        actions = {
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Box {
                        Icon(imageVector = Icons.Default.Menu, contentDescription = "Menu", tint = Color.White)
                        if (messages?.hasUnread == true) {
                            Box(Modifier.align(androidx.compose.ui.Alignment.TopEnd).size(8.dp).background(Color.Red, CircleShape))
                        }
                    }
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    modifier = Modifier.background(Color(0xFF2A2A2A))
                ) {
                    DropdownMenuItem(
                        text = { Text("Dashboard", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Dashboard, contentDescription = null, tint = Color.White) },
                        onClick = { 
                            showMenu = false
                            onNavigateToDashboard()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (spanish) "Mensajes" else "Messages", color = Color.White)
                                if (messages?.hasUnread == true) Box(Modifier.size(8.dp).background(Color.Red, CircleShape))
                                if (messages?.inboxError == true) Text("!", color = Color(0xFFFF8A80))
                            }
                        },
                        leadingIcon = { Icon(Icons.Default.Message, contentDescription = null, tint = Color.White) },
                        onClick = { showMenu = false; messages?.open?.invoke() },
                        enabled = messages != null
                    )
                    DropdownMenuItem(
                        text = { Text("Find Barbers", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.White) },
                        onClick = { 
                            showMenu = false
                            onNavigateToHome()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Profile", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = Color.White) },
                        onClick = { 
                            showMenu = false
                            onNavigateToProfile()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Payments & History", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.History, contentDescription = null, tint = Color.White) },
                        onClick = { 
                            showMenu = false
                            onNavigateToHistory()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Academy NB", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.School, contentDescription = null, tint = Color.White) },
                        onClick = {
                            showMenu = false
                            onNavigateToAcademy()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Shop", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.White) },
                        onClick = { 
                            showMenu = false
                            onNavigateToShop()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (spanish) "Favoritos" else "Favorites", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, tint = Color.White) },
                        onClick = { showMenu = false; openFavorites?.invoke() },
                        enabled = openFavorites != null
                    )
                    DropdownMenuItem(
                        text = { Text(if (spanish) "Configuración" else "Settings", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White) },
                        onClick = { showMenu = false; openSettings?.invoke() },
                        enabled = openSettings != null
                    )
                    HorizontalDivider(color = Color.Gray.copy(alpha = 0.3f))
                    DropdownMenuItem(
                        text = { Text("Logout", color = Color(0xFFE74C3C)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color(0xFFE74C3C)) },
                        onClick = { 
                            showMenu = false
                            onLogout()
                        }
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color(0xFF1E1E1E),
            titleContentColor = Color.White,
            actionIconContentColor = Color.White
        )
    )
}
