package com.nearbarbers.app.presentation.barber

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.nearbarbers.app.core.components.BarberCareOptionsPreview
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.barber.Barber
import com.nearbarbers.app.domain.booking.Service
import com.nearbarbers.app.domain.language.AppLanguage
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
    onBookNow: () -> Unit,
    onMessage: (() -> Unit)? = null,
    isPreview: Boolean = false
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // ✅ HERO SECTION (Cover Image)
            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                // Background cover image
                if (barber.coverImageUrl != null) {
                    AsyncImage(
                        model = barber.coverImageUrl,
                        contentDescription = "Cover Image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1E1E1E)))
                }

                // Dark Gradient overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                                startY = 150f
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

                // Preview Badge
                if (isPreview) {
                    Surface(
                        modifier = Modifier
                            .padding(top = 48.dp, end = 16.dp)
                            .align(Alignment.TopEnd),
                        color = Color(0xFF4CAF50).copy(alpha = 0.8f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "PREVIEW MODE",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            // ✅ PROFILE INFO SECTION (Overlapping Hero)
            Column(
                modifier = Modifier
                    .offset(y = (-50).dp)
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Shield Profile Pic with border to pop from cover
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(ShieldShape)
                            .background(Color(0xFF0F0F0F), ShieldShape)
                            .padding(2.dp)
                            .border(3.dp, Color(0xFF0F0F0F), ShieldShape)
                            .clip(ShieldShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (barber.profileImageUrl != null) {
                            AsyncImage(
                                model = barber.profileImageUrl,
                                contentDescription = "Profile Picture",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF2A2A2A)), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = Color.Gray
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = barber.name,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            )
                            if (barber.isVerified) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Verified",
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            text = barber.specialty,
                            style = MaterialTheme.typography.bodyMedium.copy(color = Color.Gray)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f", barber.rating),
                        style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Surface(
                        color = Color(0xFF388E3C).copy(alpha = 0.2f),
                        shape = RoundedCornerShape(4.dp),
                        border = BorderStroke(1.dp, Color(0xFF388E3C))
                    ) {
                        Text(
                            text = "Professional",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // ✅ ABOUT / BIO SECTION
            if (barber.bio.isNotBlank()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "About",
                        style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = barber.bio,
                        style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFFB0B0B0), lineHeight = 22.sp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            if (barber.careOptions.isNotEmpty()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                    BarberCareOptionsPreview(
                        selected = barber.careOptions,
                        isSpanish = LocalAppLanguage.current == AppLanguage.SPANISH
                    )
                }
            }

            // ✅ PORTFOLIO SECTION
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Portfolio",
                    style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val portfolioImages = barber.galleryUrls.take(3)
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

        // ✅ FOOTER BUTTON
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            color = Color.Black.copy(alpha = 0.8f),
            shadowElevation = 8.dp
        ) {
            if (isPreview) {
                Text(
                    text = "This is how your profile looks to clients.\nUse Dashboard to edit services or gallery.",
                    modifier = Modifier.padding(16.dp),
                    color = Color.Gray,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
            } else {
                Column {
                    if (onMessage != null) {
                        Button(onClick = onMessage, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text(if (LocalAppLanguage.current == AppLanguage.SPANISH) "Enviar mensaje" else "Message")
                        }
                    }
                    if (!barber.isVerified) {
                        Text(
                            text = if (LocalAppLanguage.current == AppLanguage.SPANISH)
                                "Las citas no están disponibles hasta que se verifique al barbero."
                            else "Booking is unavailable until this barber is verified.",
                            modifier = Modifier.padding(16.dp),
                            color = Color.Gray,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    } else {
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
        }
    }
}
