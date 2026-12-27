package com.voicecloner.celebritycloner.ui.components.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.voicecloner.celebritycloner.ui.theme.ColorPrimary
import com.voicecloner.celebritycloner.ui.theme.ColorPrimaryCyan
import com.voicecloner.celebritycloner.ui.theme.ColorSurfaceAlt

val brandGradient = Brush.linearGradient(listOf(ColorPrimary, ColorPrimaryCyan))

/** Animated brand waveform with a soft glow (Welcome + Splash). */
@Composable
fun Waveform(modifier: Modifier = Modifier, barCount: Int = 7) {
    val t = rememberInfiniteTransition(label = "wave")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "phase")
    val base = listOf(0.45f, 0.7f, 0.9f, 0.5f, 1f, 0.75f, 0.55f)
    Box(modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(220.dp).background(
                Brush.radialGradient(listOf(ColorPrimary.copy(alpha = 0.35f), Color.Transparent)),
                CircleShape,
            ),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(barCount) { i ->
                val h = base[i % base.size] * (0.75f + 0.25f * if (i % 2 == 0) phase else 1 - phase)
                Box(Modifier.width(9.dp).height((70 * h).dp).clip(CircleShape).background(brandGradient))
            }
        }
    }
}

/** Back arrow plus a 4-segment step indicator (segment n active when index >= n). */
@Composable
fun OnboardingTopBar(progressIndex: Int, onBack: () -> Unit, backEnabled: Boolean = true) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
        IconButton(onClick = onBack, enabled = backEnabled, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 1..4) {
                val active = i <= progressIndex
                Box(
                    Modifier.width(if (i == progressIndex) 26.dp else 14.dp).height(5.dp).clip(CircleShape)
                        .background(if (active) ColorPrimary else ColorSurfaceAlt),
                )
            }
        }
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    container: Color = Color.White,
    content: Color = Color.Black,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        modifier = modifier.fillMaxWidth().height(56.dp),
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

/** Circular progress ring, [progress] in 0..1. */
@Composable
fun ProgressRing(progress: Float, size: Dp = 160.dp) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = 10.dp.toPx()
            drawArc(ColorSurfaceAlt, 0f, 360f, false, style = Stroke(stroke))
            drawArc(brandGradient, -90f, 360f * progress, false, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text("${(progress * 100).toInt()}%", fontWeight = FontWeight.Bold, style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
    }
}

/** Static waveform bars for the result player; bars light up as [progress] moves. */
@Composable
fun WaveBars(progress: Float, modifier: Modifier = Modifier) {
    val heights = listOf(0.3f, 0.6f, 0.9f, 0.5f, 0.8f, 0.4f, 0.7f, 1f, 0.55f, 0.35f, 0.75f, 0.5f, 0.9f, 0.6f, 0.4f, 0.8f, 0.3f, 0.65f, 0.45f, 0.7f)
    Canvas(modifier.fillMaxWidth().height(40.dp)) {
        val gap = this.size.width / heights.size
        heights.forEachIndexed { i, h ->
            val x = gap * i + gap / 2
            val barH = this.size.height * h
            val lit = i.toFloat() / heights.size < progress
            drawLine(
                color = if (lit) ColorPrimaryCyan else Color.Gray,
                start = Offset(x, (this.size.height - barH) / 2),
                end = Offset(x, (this.size.height + barH) / 2),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun Avatar(name: String, size: Dp, ring: Boolean = false) {
    Box(
        Modifier.size(size).clip(CircleShape).background(brandGradient)
            .then(if (ring) Modifier.padding(3.dp) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth().clip(CircleShape).background(if (ring) Color(0xFF1B1530) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                name.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString(""),
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}


