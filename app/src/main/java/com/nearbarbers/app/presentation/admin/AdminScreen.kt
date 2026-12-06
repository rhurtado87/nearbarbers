package com.nearbarbers.app.presentation.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpCenter
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nearbarbers.app.core.components.NearBarbersTopBar

@Composable
fun AdminScreen(
    onLogout: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    onNavigateToHome: () -> Unit,
    onNavigateToDashboard: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToShop: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tools", "Clients", "Barbers")

    Scaffold(
        topBar = {
            Column {
                NearBarbersTopBar(
                    title = "Admin Dashboard",
                    onNavigateBack = null, // Removed back button for main screen
                    onNavigateToHome = onNavigateToHome,
                    onNavigateToDashboard = onNavigateToDashboard,
                    onNavigateToProfile = onNavigateToProfile,
                    onNavigateToHistory = onNavigateToHistory,
                    onNavigateToShop = onNavigateToShop,
                    onLogout = onLogout
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color(0xFF1E1E1E),
                    contentColor = Color(0xFF4CAF50),
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = Color(0xFF4CAF50)
                        )
                    }
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = {
                                Text(
                                    text = title,
                                    color = if (selectedTab == index) Color(0xFF4CAF50) else Color.Gray,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            icon = {
                                val icon = when (index) {
                                    0 -> Icons.Default.Build
                                    1 -> Icons.Default.Person
                                    else -> Icons.Default.Store
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selectedTab == index) Color(0xFF4CAF50) else Color.Gray
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            color = Color(0xFF121212)
        ) {
            when (selectedTab) {
                0 -> ManagementToolsDashboard()
                1 -> ClientsDashboard()
                2 -> BarbersDashboard()
            }
        }
    }
}

@Composable
fun ManagementToolsDashboard() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "System Tools",
            style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(24.dp))

        // Tool Grid
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ToolCard(
                    title = "Analytics",
                    subtitle = "Traffic & Bookings",
                    icon = Icons.Default.BarChart,
                    modifier = Modifier.weight(1f),
                    onClick = { /* Navigate to Analytics */ }
                )
                ToolCard(
                    title = "System",
                    subtitle = "App Settings",
                    icon = Icons.Default.Settings,
                    modifier = Modifier.weight(1f),
                    onClick = { /* Navigate to Settings */ }
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ToolCard(
                    title = "Audit Logs",
                    subtitle = "History & Security",
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    modifier = Modifier.weight(1f),
                    onClick = { /* Navigate to Logs */ }
                )
                ToolCard(
                    title = "Support",
                    subtitle = "User Tickets",
                    icon = Icons.AutoMirrored.Filled.HelpCenter,
                    modifier = Modifier.weight(1f),
                    onClick = { /* Navigate to Support */ }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Recent Activity / Summary Section
        Text(
            text = "Activity Feed",
            style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ActivityItem("New Barber registration", "David Romero", "5 mins ago")
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(alpha = 0.2f))
                ActivityItem("Payment processed", "$45.00 - Order #8821", "12 mins ago")
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.Gray.copy(alpha = 0.2f))
                ActivityItem("New Support Ticket", "App crashing on login", "1 hour ago")
            }
        }
    }
}

@Composable
private fun ActivityItem(title: String, detail: String, time: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(Color(0xFF4CAF50), CircleShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = title, color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(text = detail, color = Color.Gray, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(text = time, color = Color.Gray, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun ToolCard(
    title: String, 
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector, 
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(110.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = Color.Gray, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun ClientsDashboard() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "User Management",
            style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        val mockClients = listOf("Alice Freeman", "Bob Smith", "Charlie Davis")
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(mockClients) { client ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color.Gray)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = client, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(text = "Client since 2023", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { /* Action */ }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.Gray)
                        }
                        IconButton(onClick = { /* Action */ }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFE74C3C))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BarbersDashboard() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Barber Directory",
            style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
        )
        Spacer(modifier = Modifier.height(16.dp))

        val mockBarbers = listOf("John Smith", "Mike Johnson", "David Romero")

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(mockBarbers) { barber ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Store, contentDescription = null, tint = Color(0xFF4CAF50))
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = barber, color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(text = "Active Shop", color = Color(0xFF4CAF50), style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = { /* Action */ },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Manage", color = Color(0xFF4CAF50), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
