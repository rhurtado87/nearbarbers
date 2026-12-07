package com.nearbarbers.app.core.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.nearbarbers.app.R

@Composable
fun BarberBackground(showLogo: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "barber tools")
    val floatOffset by transition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
        label = "floating"
    )
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF0C1512), Color(0xFF101313), Color(0xFF0A0F0D)))
        )
    ) {
        if (showLogo) {
            Image(
                painter = painterResource(R.drawable.app_logo_nb),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth().align(Alignment.Center).alpha(0.18f)
            )
        }
        Icon(
            imageVector = Icons.Default.ContentCut,
            contentDescription = null,
            tint = Color(0xFF5DAE87).copy(alpha = 0.24f),
            modifier = Modifier.align(Alignment.TopStart).padding(start = 28.dp, top = 60.dp)
                .offset(y = floatOffset.dp).rotate(-24f).size(42.dp)
        )
        Icon(
            imageVector = Icons.Default.Brush,
            contentDescription = null,
            tint = Color(0xFF5DAE87).copy(alpha = 0.2f),
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 24.dp, top = 160.dp)
                .offset(y = (-floatOffset).dp).rotate(24f).size(38.dp)
        )
        Canvas(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 34.dp, bottom = 175.dp)
                .offset(y = floatOffset.dp).rotate(-25f).size(width = 48.dp, height = 32.dp)
        ) {
            val color = Color(0xFF5DAE87).copy(alpha = 0.25f)
            val stroke = 3.dp.toPx()
            drawLine(color, Offset(0f, size.height * 0.2f), Offset(size.width, size.height * 0.2f), stroke, StrokeCap.Round)
            for (tooth in 0..8) {
                val x = size.width * tooth / 8f
                drawLine(color, Offset(x, size.height * 0.2f), Offset(x, size.height * 0.9f), stroke, StrokeCap.Round)
            }
        }
        Icon(
            imageVector = Icons.Default.ContentCut,
            contentDescription = null,
            tint = Color(0xFF5DAE87).copy(alpha = 0.16f),
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 28.dp, bottom = 110.dp)
                .offset(y = (-floatOffset).dp).rotate(34f).size(32.dp)
        )
    }
}
