package io.github.aurelbec.potiwotah.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.domain.MascotStage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.sin

// Chaque planche contient quatre poses entières. Les centres des colonnes sont
// recalés sur le corps pour que les pieds restent en place pendant le geste.
internal class PhotoGesture(
    val drawable: Int,
    private val left: Int,
    private val right: Int,
    private val times: List<Int>,
    private val poses: List<Int> = listOf(0, 1, 2, 3, 2, 1, 0),
    private val jump: Boolean = false,
    private val topOffset: Int = 0,
    private val bottomOffset: Int = topOffset,
) {
    val duration = times.last()
    fun poseAt(ms: Int): Int {
        val index = times.indexOfFirst { ms < it }
        return poses.getOrElse(index) { poses.last() }
    }
    fun center(pose: Int) = if (pose % 2 == 0) left else right
    fun offset(pose: Int, ms: Int): Float {
        val baseline = if (pose < 2) topOffset else bottomOffset
        if (!jump || ms !in 80..440) return baseline.toFloat()
        return baseline - 21f * sin(Math.PI * (ms - 80) / 360).toFloat()
    }
}

// Fin de chaque pose en ms, d'après docs/preview/gestes. La sirène salue deux fois.
internal fun MascotStage.photoGesture(): PhotoGesture = when (this) {
    MascotStage.PIRATE -> PhotoGesture(
        R.drawable.gesture_pirate, 313, 313, listOf(100, 175, 250, 810, 910, 995, 1100), jump = true,
    )
    MascotStage.CHAMPION -> PhotoGesture(
        R.drawable.gesture_champion, 325, 299, listOf(90, 160, 235, 610, 705, 800, 900), jump = true,
    )
    MascotStage.CACTUS -> PhotoGesture(
        R.drawable.gesture_cactus, 323, 323, listOf(115, 235, 375, 695, 845, 1010, 1170), topOffset = 21,
    )
    MascotStage.CAMEL -> PhotoGesture(
        R.drawable.gesture_camel, 330, 330, listOf(125, 225, 330, 450, 535, 620, 740),
    )
    MascotStage.FISH -> PhotoGesture(
        R.drawable.gesture_fish, 324, 301, listOf(120, 235, 350, 630, 730, 810, 950),
        topOffset = 13, bottomOffset = 5,
    )
    MascotStage.MERMAID -> PhotoGesture(
        R.drawable.gesture_mermaid, 314, 298, listOf(110, 205, 315, 500, 630, 830, 935, 1035, 1170),
        poses = listOf(0, 1, 2, 3, 2, 3, 2, 1, 0),
    )
}

@Composable
internal fun PhotoGestureCat(stage: MascotStage, reaction: Int, taps: Int, modifier: Modifier) {
    val gesture = remember(stage) { stage.photoGesture() }
    val resources = LocalContext.current.resources
    var sheet by remember(stage) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(stage) {
        sheet = withContext(Dispatchers.Default) {
            BitmapFactory.decodeResource(resources, gesture.drawable)?.asImageBitmap()?.apply { prepareToDraw() }
        }
    }

    // Une prise peut changer le stade pendant le chargement. Seul un geste
    // terminé est consommé, pour le rejouer sur le nouveau chat si nécessaire.
    val event = reaction to taps
    var played by remember { mutableStateOf(reaction to 0) }
    val elapsed = remember(stage) { Animatable(0f) }
    val image = sheet
    LaunchedEffect(event, image) {
        if (image != null && played != event) {
            elapsed.snapTo(0f)
            elapsed.animateTo(gesture.duration.toFloat(), tween(gesture.duration, easing = LinearEasing))
            played = event
        }
    }
    if (image == null) {
        androidx.compose.foundation.Image(painterResource(stage.art.photo), stage.label, modifier)
        return
    }

    Canvas(modifier, contentDescription = stage.label) {
        val ms = elapsed.value.toInt()
        val pose = gesture.poseAt(ms)
        val cell = image.width / 2
        val scale = minOf(size.width / 480f, size.height / 640f)
        val side = (cell * scale).roundToInt()
        val x = size.width / 2 - gesture.center(pose) * scale
        val y = (size.height - cell * scale) / 2 + gesture.offset(pose, ms) * scale
        translate(x, y) {
            drawImage(
                image,
                srcOffset = IntOffset(pose % 2 * cell, pose / 2 * cell),
                srcSize = IntSize(cell, cell),
                dstSize = IntSize(side, side),
            )
        }
    }
}
