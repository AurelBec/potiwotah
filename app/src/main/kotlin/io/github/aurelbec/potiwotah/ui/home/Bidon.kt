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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.aurelbec.potiwotah.ui.formatNumber
import kotlin.math.PI
import kotlin.math.sin

/** La ligne d'objectif est à 80 % de la hauteur : la place au-dessus sert au stade sirène. */
private const val GOAL_HEIGHT = 0.8f

private val WaterTop = Color(0xFF7CCBEB)
private val WaterBottom = Color(0xFF3A8FB7)

/**
 * Le bidon du jour, gradué tous les 500 ml : le niveau monte avec un rebond et, si [animated],
 * sa surface ondule.
 */
@Composable
fun Bidon(totalMl: Int, goalMl: Int, animated: Boolean, modifier: Modifier = Modifier) {
    val capacity = goalMl / GOAL_HEIGHT
    val level by animateFloatAsState(
        targetValue = if (goalMl <= 0) 0f else (totalMl / capacity).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "level",
    )
    val phase = if (animated) wavePhase() else 0f
    val glass = MaterialTheme.colorScheme.outline
    val cap = MaterialTheme.colorScheme.primary
    val goalColor = MaterialTheme.colorScheme.tertiary
    val labelStyle = MaterialTheme.typography.labelMedium.copy(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Bold,
    )
    val goalStyle = labelStyle.copy(color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.ExtraBold)
    val measurer = rememberTextMeasurer()
    val step = if (goalMl <= 2000) 500 else 1000
    val ticks = if (goalMl > step) (step until goalMl step step).toList() else emptyList()

    Canvas(
        modifier
            .size(width = 240.dp, height = 216.dp)
            .semantics { contentDescription = "Bidon : ${formatNumber(totalMl)} ml sur ${formatNumber(goalMl)}" },
    ) {
        val bottleWidth = 116.dp.toPx()
        val left = (size.width - bottleWidth) / 2
        val capHeight = 14.dp.toPx()
        val neckHeight = 10.dp.toPx()
        val top = capHeight + neckHeight
        val bodyHeight = size.height - top
        fun yOf(ml: Float) = top + bodyHeight * (1f - ml / capacity)

        drawRoundRect(
            color = cap,
            topLeft = Offset(left + bottleWidth * 0.29f, 0f),
            size = Size(bottleWidth * 0.42f, capHeight),
            cornerRadius = CornerRadius(6.dp.toPx()),
        )
        drawRect(
            color = glass,
            topLeft = Offset(left + bottleWidth * 0.22f, capHeight),
            size = Size(bottleWidth * 0.56f, neckHeight),
            style = Stroke(width = 3.dp.toPx()),
        )

        val body = Path().apply {
            addRoundRect(RoundRect(left, top, left + bottleWidth, size.height, CornerRadius(28.dp.toPx())))
        }
        val goalY = top + bodyHeight * (1f - GOAL_HEIGHT)
        clipPath(body) {
            val waterTop = top + bodyHeight * (1f - level)
            val amplitude = if (animated && level in 0.01f..0.99f) 5.dp.toPx() else 0f
            val wave = Path().apply {
                moveTo(left, size.height)
                lineTo(left, waterTop)
                var x = 0f
                while (x <= bottleWidth) {
                    lineTo(left + x, waterTop + amplitude * sin(phase + x / bottleWidth * 2f * PI.toFloat()))
                    x += 4f
                }
                lineTo(left + bottleWidth, size.height)
                close()
            }
            drawPath(wave, Brush.verticalGradient(listOf(WaterTop, WaterBottom), startY = waterTop, endY = size.height))
            ticks.forEach { ml ->
                val y = yOf(ml.toFloat())
                drawLine(glass, Offset(left, y), Offset(left + 14.dp.toPx(), y), strokeWidth = 2.dp.toPx())
            }
            drawLine(
                color = goalColor,
                start = Offset(left, goalY),
                end = Offset(left + bottleWidth, goalY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
            )
        }
        drawPath(body, glass, style = Stroke(width = 3.dp.toPx()))

        val labelX = left + bottleWidth + 8.dp.toPx()
        ticks.forEach { ml ->
            val layout = measurer.measure(formatNumber(ml), labelStyle)
            drawText(layout, topLeft = Offset(labelX, yOf(ml.toFloat()) - layout.size.height / 2f))
        }
        val goalLayout = measurer.measure(formatNumber(goalMl), goalStyle)
        drawText(goalLayout, topLeft = Offset(labelX, goalY - goalLayout.size.height / 2f))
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
