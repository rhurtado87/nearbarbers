package com.nearbarbers.app.presentation.barber

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.booking.Service
import java.util.Locale

// Custom Shield Shape for the profile picture
val ShieldShape = GenericShape { size, _ ->
    moveTo(0f, size.height * 0.2f)
    lineTo(0f, size.height * 0.8f)
    cubicTo(0f, size.height * 0.9f, size.width * 0.2f, size.height, size.width * 0.5f, size.height)
    cubicTo(size.width * 0.8f, size.height, size.width, size.height * 0.9f, size.width, size.height * 0.8f)
    lineTo(size.width, size.height * 0.2f)
    cubicTo(size.width, size.height * 0.1f, size.width * 0.8f, 0f, size.width * 0.5f, 0f)
    cubicTo(size.width * 0.2f, 0f, 0f, size.height * 0.1f, 0f, size.height * 0.2f)
}

@Composable
fun BarberProfileScreen(
    barber: Barber,
    onNavigateBack: () -> Unit,
    onBookNow: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // ✅ TOP HERO SECTION
            Box(modifier = Modifier.fillMaxWidth().height(450.dp)) {
                // Main background image
                AsyncImage(
                    model = if (barber.galleryUrls.isNotEmpty()) barber.galleryUrls.first() else null,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Dark Gradient overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f)),
                                startY = 400f
                            )
                        )
                )

                // Back Button
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .padding(top = 48.dp, start = 16.dp)
                        .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }

                // Profile Info Row (Shield + Name + Badges)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Shield Profile Pic
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(ShieldShape)
                                .border(2.dp, Color.White.copy(alpha = 0.8f), ShieldShape)
                        ) {
                            AsyncImage(
                                model = if (barber.galleryUrls.size > 1) barber.galleryUrls[1] else barber.galleryUrls.firstOrNull(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = barber.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Verified",
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = Color(0xFF388E3C).copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "Pro Barber",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(20.dp))
                                Text(
                                    text = String.format(Locale.getDefault(), "%.1f", barber.rating),
                                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Experience & Specialties
                    Text("• 10 Years Experience", color = Color.White.copy(alpha = 0.9f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("• ${barber.specialty}", color = Color.White.copy(alpha = 0.9f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
            }

            // ✅ PORTFOLIO SECTION
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Portfolio",
                    style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Display up to 3 portfolio items
                    val portfolioImages = barber.galleryUrls.drop(1).take(3)
                    portfolioImages.forEach { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = "Work sample",
                            modifier = Modifier
                                .weight(1f)
                                .height(140.dp)
                                .clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    
                    // Fill remaining slots if less than 3 images
                    repeat(3 - portfolioImages.size) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(140.dp)
                                .background(Color(0xFF1E1E1E), RoundedCornerShape(8.dp))
                        )
                    }
                }
            }

            // ✅ SERVICES SECTION
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Services",
                    style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(12.dp))

                barber.services.forEach { service ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = service.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text(text = "${service.durationMinutes} mins", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = String.format(Locale.getDefault(), "$%.2f", service.price),
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(100.dp))
        }

        // ✅ BOOK NOW BUTTON
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            color = Color.Black.copy(alpha = 0.8f),
            shadowElevation = 8.dp
        ) {
            Button(
                onClick = onBookNow,
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Book Appointment", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
    }
}
