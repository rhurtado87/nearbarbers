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
    onLogout: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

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
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Menu",
                        tint = Color.White
                    )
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
                        text = { Text("Shop", color = Color.White) },
                        leadingIcon = { Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.White) },
                        onClick = { 
                            showMenu = false
                            onNavigateToShop()
                        }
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
