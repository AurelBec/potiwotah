package io.github.aurelbec.potiwotah.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.painterResource
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.R

internal data class FaceArea(val x: Int, val y: Int, val width: Int, val height: Int)
internal data class Expression(val eyes: Int, val mouth: Int? = null)

internal data class PhotoFace(
    val eyes: FaceArea,
    val mouth: FaceArea,
    val blink: Int,
    val happy: Expression,
    val surprised: Expression,
)

// Coordonnées dans le repère des photos d’origine, en pixels.
internal fun MascotStage.photoFace(): PhotoFace = when (this) {
    MascotStage.CACTUS -> PhotoFace(
        eyes = FaceArea(120, 135, 228, 145),
        mouth = FaceArea(177, 206, 114, 94),
        blink = R.drawable.face_cactus_blink_eyes,
        happy = Expression(R.drawable.face_cactus_happy_eyes, R.drawable.face_cactus_happy_mouth),
        surprised = Expression(R.drawable.face_cactus_surprise_eyes, R.drawable.face_cactus_surprise_mouth),
    )
    MascotStage.CAMEL -> PhotoFace(
        eyes = FaceArea(126, 129, 196, 84),
        mouth = FaceArea(173, 203, 98, 64),
        blink = R.drawable.face_camel_blink_eyes,
        happy = Expression(R.drawable.face_camel_happy_eyes, R.drawable.face_camel_happy_mouth),
        surprised = Expression(R.drawable.face_camel_surprise_eyes, R.drawable.face_camel_surprise_mouth),
    )
    MascotStage.PIRATE -> PhotoFace(
        eyes = FaceArea(244, 157, 90, 84),
        mouth = FaceArea(184, 219, 106, 86),
        blink = R.drawable.face_pirate_blink_eyes,
        happy = Expression(R.drawable.face_pirate_happy_eyes, R.drawable.face_pirate_happy_mouth),
        surprised = Expression(R.drawable.face_pirate_surprise_eyes, R.drawable.face_pirate_surprise_mouth),
    )
    MascotStage.FISH -> PhotoFace(
        eyes = FaceArea(136, 159, 194, 84),
        mouth = FaceArea(184, 228, 94, 76),
        blink = R.drawable.face_fish_blink_eyes,
        happy = Expression(R.drawable.face_fish_happy_eyes, R.drawable.face_fish_happy_mouth),
        surprised = Expression(R.drawable.face_fish_surprise_eyes, R.drawable.face_fish_surprise_mouth),
    )
    MascotStage.CHAMPION -> PhotoFace(
        eyes = FaceArea(137, 142, 200, 84),
        mouth = FaceArea(178, 210, 104, 72),
        blink = R.drawable.face_champion_blink_eyes,
        happy = Expression(R.drawable.face_champion_happy_eyes, R.drawable.face_champion_happy_mouth),
        surprised = Expression(R.drawable.face_champion_surprise_eyes, R.drawable.face_champion_surprise_mouth),
    )
    MascotStage.MERMAID -> PhotoFace(
        eyes = FaceArea(122, 120, 193, 84),
        mouth = FaceArea(161, 184, 114, 96),
        blink = R.drawable.face_mermaid_blink_eyes,
        happy = Expression(R.drawable.face_mermaid_happy_eyes, R.drawable.face_mermaid_happy_mouth),
        surprised = Expression(R.drawable.face_mermaid_surprise_eyes, R.drawable.face_mermaid_surprise_mouth),
    )
}

@Composable
internal fun AnimatedPhoto(
    stage: MascotStage,
    blinking: Boolean,
    reaction: PhotoReaction?,
    modifier: Modifier,
) {
    val face = remember(stage) { stage.photoFace() }
    val expression = when (reaction) {
        PhotoReaction.INTAKE -> face.happy
        PhotoReaction.TAP -> face.surprised
        null -> if (blinking) Expression(face.blink) else null
    }
    val base = painterResource(stage.art.photo)
    val eyes = expression?.let { painterResource(it.eyes) }
    val mouth = expression?.mouth?.let { painterResource(it) }

    Canvas(modifier, contentDescription = stage.label) {
        // Une seule transformation pour le corps et les calques, y compris pendant le rebond.
        val photo = Size(480f, 640f)
        val factor = minOf(size.width / photo.width, size.height / photo.height)
        withTransform({
            translate((size.width - photo.width * factor) / 2, (size.height - photo.height * factor) / 2)
            scale(factor, factor, pivot = androidx.compose.ui.geometry.Offset.Zero)
        }) {
            with(base) { draw(photo) }
            if (eyes != null) {
                val area = face.eyes
                translate(area.x.toFloat(), area.y.toFloat()) {
                    with(eyes) { draw(Size(area.width.toFloat(), area.height.toFloat())) }
                }
            }
            if (mouth != null) {
                val area = face.mouth
                translate(area.x.toFloat(), area.y.toFloat()) {
                    with(mouth) { draw(Size(area.width.toFloat(), area.height.toFloat())) }
                }
            }
        }
    }
}

internal enum class PhotoReaction { INTAKE, TAP }
