package io.github.aurelbec.potiwotah.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.CatStyle
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.Vessel
import kotlinx.coroutines.delay

data class CatPoses(val idle: Int, val blink: Int, val cheer: Int)

data class CatArt(
    val photo: Int,
    val badge: Int,
    val ginger: CatPoses,
    val tuxedo: CatPoses,
    val grayTabby: CatPoses,
) {
    fun poses(style: CatStyle): CatPoses = when (style) {
        CatStyle.PHOTO -> CatPoses(photo, photo, photo)
        CatStyle.GINGER -> ginger
        CatStyle.TUXEDO -> tuxedo
        CatStyle.GRAY_TABBY -> grayTabby
    }
}

private fun illustrations(stage: MascotStage): CatArt = when (stage) {
    MascotStage.CACTUS -> CatArt(
        R.drawable.photo_cactus, R.drawable.stage_0,
        ginger = CatPoses(R.drawable.toon_cactus_idle, R.drawable.toon_cactus_blink, R.drawable.toon_cactus_cheer),
        tuxedo = CatPoses(R.drawable.toon_tux_cactus_idle, R.drawable.toon_tux_cactus_blink, R.drawable.toon_tux_cactus_cheer),
        grayTabby = CatPoses(R.drawable.toon_gray_cactus_idle, R.drawable.toon_gray_cactus_blink, R.drawable.toon_gray_cactus_cheer),
    )
    MascotStage.CAMEL -> CatArt(
        R.drawable.photo_camel, R.drawable.stage_1,
        ginger = CatPoses(R.drawable.toon_camel_idle, R.drawable.toon_camel_blink, R.drawable.toon_camel_cheer),
        tuxedo = CatPoses(R.drawable.toon_tux_camel_idle, R.drawable.toon_tux_camel_blink, R.drawable.toon_tux_camel_cheer),
        grayTabby = CatPoses(R.drawable.toon_gray_camel_idle, R.drawable.toon_gray_camel_blink, R.drawable.toon_gray_camel_cheer),
    )
    MascotStage.PIRATE -> CatArt(
        R.drawable.photo_pirate, R.drawable.stage_2,
        ginger = CatPoses(R.drawable.toon_pirate_idle, R.drawable.toon_pirate_blink, R.drawable.toon_pirate_cheer),
        tuxedo = CatPoses(R.drawable.toon_tux_pirate_idle, R.drawable.toon_tux_pirate_blink, R.drawable.toon_tux_pirate_cheer),
        grayTabby = CatPoses(R.drawable.toon_gray_pirate_idle, R.drawable.toon_gray_pirate_blink, R.drawable.toon_gray_pirate_cheer),
    )
    MascotStage.FISH -> CatArt(
        R.drawable.photo_fish, R.drawable.stage_3,
        ginger = CatPoses(R.drawable.toon_fish_idle, R.drawable.toon_fish_blink, R.drawable.toon_fish_cheer),
        tuxedo = CatPoses(R.drawable.toon_tux_fish_idle, R.drawable.toon_tux_fish_blink, R.drawable.toon_tux_fish_cheer),
        grayTabby = CatPoses(R.drawable.toon_gray_fish_idle, R.drawable.toon_gray_fish_blink, R.drawable.toon_gray_fish_cheer),
    )
    MascotStage.CHAMPION -> CatArt(
        R.drawable.photo_champion, R.drawable.stage_4,
        ginger = CatPoses(R.drawable.toon_champion_idle, R.drawable.toon_champion_blink, R.drawable.toon_champion_cheer),
        tuxedo = CatPoses(R.drawable.toon_tux_champion_idle, R.drawable.toon_tux_champion_blink, R.drawable.toon_tux_champion_cheer),
        grayTabby = CatPoses(R.drawable.toon_gray_champion_idle, R.drawable.toon_gray_champion_blink, R.drawable.toon_gray_champion_cheer),
    )
    MascotStage.MERMAID -> CatArt(
        R.drawable.photo_mermaid, R.drawable.stage_5,
        ginger = CatPoses(R.drawable.toon_mermaid_idle, R.drawable.toon_mermaid_blink, R.drawable.toon_mermaid_cheer),
        tuxedo = CatPoses(R.drawable.toon_tux_mermaid_idle, R.drawable.toon_tux_mermaid_blink, R.drawable.toon_tux_mermaid_cheer),
        grayTabby = CatPoses(R.drawable.toon_gray_mermaid_idle, R.drawable.toon_gray_mermaid_blink, R.drawable.toon_gray_mermaid_cheer),
    )
}

private val illustrationsByStage = MascotStage.entries.associateWith(::illustrations)

val MascotStage.art: CatArt get() = illustrationsByStage.getValue(this)

fun MascotStage.picture(appearance: Appearance): Int = art.poses(appearance.catStyle).idle

// Distance du centre aux pattes visibles, au repos. Les planches de gestes ont
// plus de transparence en bas que les photos. L’ombre reste au sol pendant un saut.
internal fun MascotStage.groundY(appearance: Appearance, width: Float, height: Float): Float {
    if (appearance.catStyle != CatStyle.PHOTO) {
        val feet = if (this == MascotStage.MERMAID) 239f else 271f
        return height / 2 + feet * minOf(width / 440f, height / 560f)
    }
    val feet = if (appearance.animations && appearance.photoGestures) {
        // Cellules de 627 px après les décalages de PhotoGesture.offset.
        when (this) {
            MascotStage.CACTUS, MascotStage.PIRATE -> 292f
            MascotStage.CAMEL -> 296f
            MascotStage.FISH -> 294f
            MascotStage.CHAMPION -> 290f
            MascotStage.MERMAID -> 288f
        }
    } else if (this == MascotStage.MERMAID) 306f else 313f
    return height / 2 + feet * minOf(width / 480f, height / 640f)
}

val Vessel.picture: Int get() = when (this) {
    Vessel.SMALL_GLASS -> R.drawable.glass
    Vessel.CUP -> R.drawable.cup
    Vessel.FLASK -> R.drawable.flask
}

@Composable
fun Potichat(stage: MascotStage, appearance: Appearance, modifier: Modifier = Modifier) {
    Image(painterResource(stage.picture(appearance)), stage.label, modifier)
}

@Composable
fun AnimatedCat(stage: MascotStage, appearance: Appearance, reaction: Int, modifier: Modifier, onTap: () -> Unit) {
    if (!appearance.animations) {
        val target = if (appearance.encouragements) modifier.clickable(
            interactionSource = null, indication = null, onClickLabel = "Changer de phrase", onClick = onTap,
        ) else modifier
        Potichat(stage, appearance, target)
        return
    }
    var taps by remember { mutableIntStateOf(0) }
    val interactive = modifier.clickable(
        interactionSource = null, indication = null, onClickLabel = "Faire réagir le chat",
    ) { taps++; onTap() }
    if (appearance.catStyle == CatStyle.PHOTO && appearance.photoGestures) {
        PhotoGestureCat(stage, reaction, taps, interactive)
        return
    }
    val bounce = remember { Animatable(0f) }
    var blinking by remember { mutableStateOf(false) }
    var previousIntake by remember { mutableIntStateOf(reaction) }
    var expression by remember { mutableStateOf<PhotoReaction?>(null) }
    LaunchedEffect(appearance.catStyle) {
        blinking = false
        while (true) {
            delay(3900)
            blinking = true
            delay(130)
            blinking = false
        }
    }
    LaunchedEffect(taps, reaction) {
        if (taps > 0 || reaction != previousIntake) {
            expression = if (reaction != previousIntake) PhotoReaction.INTAKE else PhotoReaction.TAP
            previousIntake = reaction
            bounce.snapTo(0f)
            bounce.animateTo(0f, keyframes {
                durationMillis = 720
                1f at 190
                0.45f at 400
                0.6f at 500
            })
            delay(530)
            expression = null
        }
    }
    val target = interactive.graphicsLayer {
        translationY = -10.dp.toPx() * bounce.value
        rotationZ = -4f * bounce.value
    }
    if (appearance.catStyle == CatStyle.PHOTO) {
        AnimatedPhoto(stage, blinking, expression, target)
        return
    }
    val poses = stage.art.poses(appearance.catStyle)
    val frame = when {
        bounce.value > 0.22f -> poses.cheer
        blinking -> poses.blink
        else -> poses.idle
    }
    Image(painterResource(frame), stage.label, target)
}
