package io.github.aurelbec.potiwotah.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.domain.CatStyle
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.Vessel
import kotlinx.coroutines.delay

data class CatArt(val photo: Int, val idle: Int, val blink: Int, val cheer: Int, val badge: Int)

val MascotStage.art: CatArt get() = when (this) {
    MascotStage.CACTUS -> CatArt(R.drawable.photo_cactus, R.drawable.toon_cactus_idle, R.drawable.toon_cactus_blink, R.drawable.toon_cactus_cheer, R.drawable.stage_0)
    MascotStage.CAMEL -> CatArt(R.drawable.photo_camel, R.drawable.toon_camel_idle, R.drawable.toon_camel_blink, R.drawable.toon_camel_cheer, R.drawable.stage_1)
    MascotStage.PIRATE -> CatArt(R.drawable.photo_pirate, R.drawable.toon_pirate_idle, R.drawable.toon_pirate_blink, R.drawable.toon_pirate_cheer, R.drawable.stage_2)
    MascotStage.FISH -> CatArt(R.drawable.photo_fish, R.drawable.toon_fish_idle, R.drawable.toon_fish_blink, R.drawable.toon_fish_cheer, R.drawable.stage_3)
    MascotStage.CHAMPION -> CatArt(R.drawable.photo_champion, R.drawable.toon_champion_idle, R.drawable.toon_champion_blink, R.drawable.toon_champion_cheer, R.drawable.stage_4)
    MascotStage.MERMAID -> CatArt(R.drawable.photo_mermaid, R.drawable.toon_mermaid_idle, R.drawable.toon_mermaid_blink, R.drawable.toon_mermaid_cheer, R.drawable.stage_5)
}

fun MascotStage.picture(style: CatStyle) = if (style == CatStyle.PHOTO) art.photo else art.idle

val Vessel.picture: Int get() = when (this) {
    Vessel.SMALL_GLASS -> R.drawable.glass
    Vessel.CUP -> R.drawable.cup
    Vessel.FLASK -> R.drawable.flask
}

@Composable
fun Potichat(stage: MascotStage, style: CatStyle, modifier: Modifier = Modifier) {
    Image(painterResource(stage.picture(style)), stage.label, modifier)
}

@Composable
fun AnimatedCat(stage: MascotStage, style: CatStyle, animated: Boolean, reaction: Int, modifier: Modifier) {
    if (!animated) {
        Potichat(stage, style, modifier)
        return
    }
    var taps by remember { mutableIntStateOf(0) }
    val bounce = remember { Animatable(0f) }
    var blinking by remember { mutableIntStateOf(0) }
    LaunchedEffect(style) {
        if (style == CatStyle.CARTOON) while (true) {
            delay(3900)
            blinking = 1
            delay(130)
            blinking = 0
        }
    }
    LaunchedEffect(taps, reaction) {
        if (taps + reaction > 0) {
            bounce.snapTo(0f)
            bounce.animateTo(0f, keyframes {
                durationMillis = 720
                1f at 190
                0.45f at 400
                0.6f at 500
            })
        }
    }
    val art = stage.art
    val frame = when {
        style == CatStyle.PHOTO -> art.photo
        bounce.value > 0.22f -> art.cheer
        blinking == 1 -> art.blink
        else -> art.idle
    }
    Image(
        painterResource(frame), stage.label,
        modifier.graphicsLayer {
            translationY = -10.dp.toPx() * bounce.value
            rotationZ = -4f * bounce.value
        }.clickable(interactionSource = null, indication = null, onClickLabel = "Faire réagir le chat") { taps++ },
    )
}
