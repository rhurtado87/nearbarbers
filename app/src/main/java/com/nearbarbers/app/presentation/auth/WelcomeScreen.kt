package com.nearbarbers.app.presentation.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nearbarbers.app.R
import com.nearbarbers.app.core.components.BarberBackground
import com.nearbarbers.app.core.localization.CompactLanguageSwitch
import com.nearbarbers.app.core.localization.LocalAppLanguage
import com.nearbarbers.app.domain.language.AppLanguage

private val WelcomeGreen = Color(0xFF10BC70)

@Composable
fun WelcomeScreen(onSignIn: () -> Unit, onLanguageChanged: (AppLanguage) -> Unit) {
    val spanish = LocalAppLanguage.current == AppLanguage.SPANISH

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        BarberBackground(showLogo = false)
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompactLanguageSwitch(onLanguageChanged, Modifier.align(Alignment.End))

            Spacer(Modifier.weight(0.7f))
            Image(
                painter = painterResource(R.drawable.app_logo_nb),
                contentDescription = "NearBarbers",
                modifier = Modifier.size(190.dp).drawWithContent {
                    val paint = Paint().apply { blendMode = BlendMode.Screen; alpha = 0.75f }
                    drawContext.canvas.saveLayer(Rect(Offset.Zero, size), paint)
                    drawContent()
                    drawContext.canvas.restore()
                }
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = if (spanish) "Tu estilo.\nTu barbero.\nTu comunidad." else "Your style.\nYour barber.\nYour community.",
                color = Color.White,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = if (spanish) "Descubre barberos locales, encuentra tu próximo estilo y reserva cuando mejor te convenga."
                    else "Discover local barbers, find your next look, and book a time that works for you.",
                color = Color(0xFFAAB3BA),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF0D151B), RoundedCornerShape(18.dp))
                    .padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                WelcomeFeature(Icons.Default.ContentCut, if (spanish) "Busca barberos" else "Find barbers")
                WelcomeFeature(Icons.Default.Schedule, if (spanish) "Reserva una cita" else "Book a time")
                WelcomeFeature(Icons.Default.FavoriteBorder, if (spanish) "Únete" else "Join community")
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onSignIn,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = WelcomeGreen, contentColor = Color.White)
            ) {
                Text(if (spanish) "Iniciar sesión  →" else "Sign In  →", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (spanish) "Encuentra tu nuevo comienzo." else "Find your fresh start.",
                color = Color(0xFFAAB3BA),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun WelcomeFeature(icon: ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = WelcomeGreen, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(label, color = Color.White, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}
