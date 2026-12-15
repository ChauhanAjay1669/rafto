package com.rafto.app.ui.common

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rafto.app.ui.theme.RaftoGreen

/**
 * Animated Rafto brand mark with speed-streak entrance motion.
 */
@Composable
fun RaftoAnimatedBrand(modifier: Modifier = Modifier) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }

    val scale by animateFloatAsState(
        targetValue = if (started) 1f else 0.86f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "brandScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "brandAlpha"
    )
    val streakOffset by animateFloatAsState(
        targetValue = if (started) 0f else -24f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "streakSlide"
    )

    Row(
        modifier = modifier.scale(scale).alpha(alpha),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0E47C5), Color(0xFF071F57))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val w = size.width
                val h = size.height
                // Animated amber speed streaks
                val dx = streakOffset
                drawLine(
                    color = Color(0xFFFFB020),
                    start = Offset((w * 0.12f) + dx, h * 0.56f),
                    end = Offset((w * 0.28f) + dx, h * 0.56f),
                    strokeWidth = h * 0.07f
                )
                drawLine(
                    color = Color(0xFFFFB020),
                    start = Offset((w * 0.06f) + dx, h * 0.69f),
                    end = Offset((w * 0.25f) + dx, h * 0.69f),
                    strokeWidth = h * 0.07f
                )
                drawLine(
                    color = Color(0xFFFFB020),
                    start = Offset((w * 0.0f) + dx, h * 0.82f),
                    end = Offset((w * 0.22f) + dx, h * 0.82f),
                    strokeWidth = h * 0.07f
                )
                // Stylized R leg accent
                val leg = Path().apply {
                    moveTo(w * 0.56f, h * 0.56f)
                    lineTo(w * 0.74f, h * 0.56f)
                    lineTo(w * 0.88f, h * 0.86f)
                    lineTo(w * 0.70f, h * 0.86f)
                    close()
                }
                drawPath(leg, color = Color(0xFFFFB020))
            }
            Text(
                text = "R",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic
            )
        }

        Column {
            Text(
                text = "Rafto",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Aapki Gaadi, Aapka Business",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Subtle pulsing indicator for active GPS tracking or live sync.
 */
@Composable
fun LivePulseDot(color: Color = RaftoGreen) {
    val infiniteTransition = rememberInfiniteTransition(label = "gpsPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .alpha(pulseAlpha)
            .clip(CircleShape)
            .background(color)
    )
}
