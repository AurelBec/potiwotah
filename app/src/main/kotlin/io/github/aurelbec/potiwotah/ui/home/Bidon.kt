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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Le bidon du jour : le niveau d'eau monte avec un rebond, et sa surface ondule. */
@Composable
fun Bidon(fillFraction: Float, modifier: Modifier = Modifier) {
    val level by animateFloatAsState(
        targetValue = fillFraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "level",
    )
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(durationMillis = 2_000, easing = LinearEasing)),
        label = "phase",
    )
    val water = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    val glass = MaterialTheme.colorScheme.outline

    Canvas(modifier.size(width = 140.dp, height = 200.dp)) {
        val corner = CornerRadius(32.dp.toPx())
        val outline = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
        clipPath(outline) {
            val waterTop = size.height * (1f - level)
            val amplitude = if (level in 0.01f..0.99f) 6.dp.toPx() else 0f
            val wave = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, waterTop)
                var x = 0f
                while (x <= size.width) {
                    lineTo(x, waterTop + amplitude * sin(phase + x / size.width * 2f * PI.toFloat()))
                    x += 4f
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(wave, water)
        }
        drawPath(outline, glass, style = Stroke(width = 4.dp.toPx()))
    }
}
