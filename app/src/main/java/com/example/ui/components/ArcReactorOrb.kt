package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.JarvisOrbMode
import com.example.ui.theme.AmberListening
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricSapphire
import com.example.ui.theme.VioletThinking
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcReactorOrb(
    mode: JarvisOrbMode,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 196.dp
) {
    val transition = rememberInfiniteTransition(label = "jarvis_orb")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing)),
        label = "outer_angle"
    )
    val innerAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(6800, easing = LinearEasing)),
        label = "inner_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    val primaryColor = when (mode) {
        JarvisOrbMode.LISTENING -> AmberListening
        JarvisOrbMode.THINKING -> VioletThinking
        JarvisOrbMode.SPEAKING -> ArcCyan
        JarvisOrbMode.ERROR -> CoralAlert
        JarvisOrbMode.IDLE -> ArcCyan
    }
    val secondaryColor = when (mode) {
        JarvisOrbMode.LISTENING -> CoralAlert
        JarvisOrbMode.THINKING -> ElectricSapphire
        JarvisOrbMode.SPEAKING -> ElectricSapphire
        JarvisOrbMode.ERROR -> AmberListening
        JarvisOrbMode.IDLE -> ElectricSapphire
    }
    val cd = when (mode) {
        JarvisOrbMode.LISTENING -> "Jarvis is listening. Tap to stop."
        JarvisOrbMode.THINKING -> "Jarvis is thinking."
        JarvisOrbMode.SPEAKING -> "Jarvis is speaking. Tap to interrupt."
        JarvisOrbMode.ERROR -> "Error occurred. Tap to retry voice."
        JarvisOrbMode.IDLE -> "Tap to talk to Jarvis"
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .testTag("jarvis_orb_button")
            .semantics { contentDescription = cd }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = primaryColor),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val maxR = minOf(w, h) * 0.48f
            val reactiveBoost = if (mode == JarvisOrbMode.LISTENING) rmsLevel * 0.16f else 0f
            val scale = pulse * (1f + reactiveBoost)

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryColor.copy(alpha = 0.28f), secondaryColor.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = maxR * 1.15f
                ),
                radius = maxR * 1.15f,
                center = Offset(cx, cy)
            )

            // Outer segmented arc ring
            val outerR = maxR * 0.90f
            val outerStroke = Stroke(width = 3.5f.dp.toPx(), cap = StrokeCap.Round)
            for (seg in 0 until 3) {
                drawArc(
                    color = primaryColor.copy(alpha = 0.85f),
                    startAngle = outerAngle + seg * 120f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(cx - outerR, cy - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = outerStroke
                )
            }

            // Audio ticks / telemetry notches around ring
            val tickCount = 36
            val tickBaseR = maxR * 0.77f
            for (i in 0 until tickCount) {
                val angleRad = Math.toRadians((i * (360f / tickCount) - 90f).toDouble())
                val wave = if (mode == JarvisOrbMode.LISTENING || mode == JarvisOrbMode.SPEAKING) {
                    (sin(angleRad * 4 + outerAngle * 0.08) * 0.5 + 0.5).toFloat() * (4f + rmsLevel * 10f)
                } else {
                    if (i % 3 == 0) 4f else 2f
                }
                val start = Offset(
                    cx + cos(angleRad).toFloat() * tickBaseR,
                    cy + sin(angleRad).toFloat() * tickBaseR
                )
                val end = Offset(
                    cx + cos(angleRad).toFloat() * (tickBaseR + wave.dp.toPx()),
                    cy + sin(angleRad).toFloat() * (tickBaseR + wave.dp.toPx())
                )
                drawLine(
                    color = primaryColor.copy(alpha = if (i % 3 == 0) 0.75f else 0.35f),
                    start = start,
                    end = end,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Counter-rotating inner sapphire ring
            val midR = maxR * 0.65f
            val midStroke = Stroke(width = 2.5f.dp.toPx(), cap = StrokeCap.Round)
            for (seg in 0 until 2) {
                drawArc(
                    color = secondaryColor.copy(alpha = 0.9f),
                    startAngle = innerAngle + seg * 180f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(cx - midR, cy - midR),
                    size = Size(midR * 2f, midR * 2f),
                    style = midStroke
                )
            }

            // Luminous inner reactor disc
            val coreR = maxR * 0.48f * scale.coerceAtMost(1.12f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.92f),
                        secondaryColor.copy(alpha = 0.72f),
                        Color(0xFF0A162E)
                    ),
                    center = Offset(cx, cy),
                    radius = coreR
                ),
                radius = coreR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = primaryColor.copy(alpha = 0.95f),
                radius = coreR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5f.dp.toPx())
            )
        }

        val icon = when (mode) {
            JarvisOrbMode.LISTENING -> Icons.Rounded.GraphicEq
            JarvisOrbMode.THINKING -> Icons.Rounded.AutoAwesome
            JarvisOrbMode.SPEAKING -> Icons.Rounded.GraphicEq
            JarvisOrbMode.ERROR -> Icons.Rounded.ErrorOutline
            JarvisOrbMode.IDLE -> Icons.Rounded.Mic
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(38.dp)
        )
    }
}
