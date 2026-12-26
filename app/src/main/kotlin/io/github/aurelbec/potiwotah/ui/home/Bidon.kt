package io.github.aurelbec.potiwotah.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aurelbec.potiwotah.ui.SingleLineValue
import io.github.aurelbec.potiwotah.ui.formatNumber
import io.github.aurelbec.potiwotah.ui.theme.Ink
import kotlin.math.PI
import kotlin.math.sin


@Composable
fun Bidon(totalMl: Int, goalMl: Int, animated: Boolean, modifier: Modifier) {
    val target = (totalMl.toFloat() / goalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    val level = if (animated) animateFloatAsState(
        target, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "level",
    ).value else target
    val phase = if (animated) wavePhase() else 0f
    Box(modifier.semantics {
        contentDescription = "Bidon : ${formatNumber(totalMl)} ml sur ${formatNumber(goalMl)}"
    }, contentAlignment = Alignment.Center) {
        BottleDrawing(level, phase, Modifier.fillMaxSize(), translucent = true)
        SingleLineValue("${totalMl * 100 / goalMl.coerceAtLeast(1)} %", MaterialTheme.typography.titleLarge.copy(color = Ink))
    }
}

@Composable
internal fun BottleDrawing(
    level: Float,
    phase: Float,
    modifier: Modifier,
    bodyTop: Dp? = null,
    translucent: Boolean = false,
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val line = 2.5.dp.toPx()
        val top = bodyTop?.toPx() ?: (line + h * .14f)
        val cap = Offset(w * .18f, line)
        val capSize = Size(w * .64f, top - line)
        val corner = CornerRadius(w * .08f)
        drawRoundRect(Color(0xFFFF947E), cap, capSize, corner)
        drawRoundRect(Ink, cap, capSize, corner, style = Stroke(line))
        repeat(4) {
            val x = w * (.32f + it * .12f)
            drawLine(Ink, Offset(x, top * .4f), Offset(x, top * .76f), line * .65f)
        }
        val body = Path().apply {
            addRoundRect(RoundRect(line, top, w - line, h - line, CornerRadius(w * .27f)))
        }
        clipPath(body) {
            val y = h - (h - top) * level
            val wave = Path().apply {
                moveTo(0f, h)
                for (i in 0..48) {
                    val t = i / 48f
                    lineTo(w * t, y + if (level in 0.01f..0.99f) 4.dp.toPx() * sin(phase + t * 2f * PI.toFloat()) else 0f)
                }
                lineTo(w, h)
                close()
            }
            // Deux zones distinctes pour laisser voir le décor même sous l’eau.
            clipPath(wave, clipOp = ClipOp.Difference) {
                drawRect(Color(0xFFEDFCFF), alpha = if (translucent) .78f else 1f)
            }
            drawPath(wave, Color(0xFF43C5F5), alpha = if (translucent) .87f else 1f)
            repeat(7) {
                val tick = top + (h - top) * (it + 1) / 8
                val length = if (it % 2 == 0) .14f else .08f
                drawLine(Ink, Offset(w * (1f - length), tick), Offset(w, tick), line * .7f)
            }
            drawLine(Color.White, Offset(w * .15f, h * .31f), Offset(w * .15f, h * .44f), line * 2)
        }
        drawPath(body, Ink, style = Stroke(line))
    }
}

@Composable
private fun wavePhase(): Float {
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 2_000, easing = LinearEasing)),
        label = "phase",
    )
    return phase
}
