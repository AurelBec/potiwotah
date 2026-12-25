package io.github.aurelbec.potiwotah.ui

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aurelbec.potiwotah.domain.*
import java.time.Clock
import java.time.LocalDateTime
import kotlin.math.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow

internal val LocalAmbiences = compositionLocalOf { Ambiences(null, null) }

@Composable
internal fun rememberAmbiences(clock: Clock, settings: AmbienceSettings): Ambiences {
    val ticks = remember(clock) {
        flow {
            while (true) {
                val now = LocalDateTime.now(clock)
                emit(now)
                delay(60000L - now.second * 1000 - now.nano / 1000000)
            }
        }
    }
    val now by ticks.collectAsStateWithLifecycle(initialValue = LocalDateTime.now(clock))
    return settings.resolve(now)
}

internal data class Landscape(val sky: Int, val horizon: Int, val sea: Int, val shore: Int) {
    val lightText get() = ColorUtils.calculateLuminance(sky) < .18
    fun blend(other: Landscape, t: Float): Landscape {
        fun mix(a: Int, b: Int) = ColorUtils.blendARGB(a, b, t)
        return Landscape(mix(sky, other.sky), mix(horizon, other.horizon), mix(sea, other.sea), mix(shore, other.shore))
    }
}

private fun colors(a: Int, b: Int, c: Int, d: Int) =
    Landscape(a or -0x1000000, b or -0x1000000, c or -0x1000000, d or -0x1000000)

internal fun Ambience.landscape(): Landscape {
    val (day, nightColors) = when (season) {
        Season.WINTER -> colors(0x85cbef, 0xebfaff, 0x53aaca, 0xeff9ff) to colors(0x0b1939, 0x236687, 0x174871, 0x94bcd0)
        Season.SPRING -> colors(0x8ad6ec, 0xfef1d8, 0x56c2cb, 0xd6eeac) to colors(0x201e4a, 0x64578c, 0x36457a, 0x41665d)
        Season.SUMMER -> colors(0x55cdf9, 0xcef7ff, 0x20cdd4, 0xffe7a9) to colors(0x0c1845, 0x345498, 0x165479, 0x927e80)
        Season.AUTUMN -> colors(0x82bdd7, 0xffe3b3, 0x57a3b3, 0xffcf80) to colors(0x1b1735, 0x704568, 0x41385b, 0x945658)
    }
    val dawn = colors(0x766cab, 0xffbf9d, 0xde9398, 0xffdab2)
    val dusk = colors(0x73519b, 0xff9965, 0xd66b71, 0xffbf76)
    val morning = minute - season.sunrise
    val evening = minute - season.sunset
    return when {
        morning < -60 || evening >= 60 -> nightColors
        morning < 0 -> dawn.blend(nightColors, -morning / 60f)
        morning < 115 -> dawn.blend(day, morning / 115f)
        evening < -120 -> day
        evening < 0 -> dusk.blend(day, -evening / 120f)
        else -> dusk.blend(nightColors, evening / 60f)
    }
}

@Composable
internal fun SceneryTitle(title: String) {
    val scene = LocalAmbiences.current.scenery
    val heading = @Composable { Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold) }
    if (scene == null) heading() else {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
            Scenery(scene, false, Modifier.fillMaxWidth().height(104.dp), compact = true)
            Surface(Modifier.padding(10.dp), shape = RoundedCornerShape(24.dp)) {
                Box(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { heading() }
            }
        }
    }
}

@Composable
internal fun Scenery(scene: Ambience, animate: Boolean, modifier: Modifier, compact: Boolean = false) {
    val palette = remember(scene) { scene.landscape() }
    val art = remember(scene, palette, compact) { LandscapeArt(scene, palette, compact) }
    val motion = if (animate && (scene.season != Season.SUMMER || scene.celebration != null)) {
        rememberInfiniteTransition(label = "Décor").animateFloat(
            0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "Saisons",
        )
    } else null
    Box(modifier.clipToBounds()) {
        Canvas(Modifier.matchParentSize()) {
            drawIntoCanvas { art.draw(it.nativeCanvas, size.width, size.height) }
        }
        Canvas(Modifier.matchParentSize()) {
            drawIntoCanvas { art.particles(it.nativeCanvas, size.width, size.height, motion?.value ?: .36f) }
        }
    }
}

private val festive = intArrayOf(0xffff686e.toInt(), 0xffffc343.toInt(), 0xff75e5c4.toInt(), 0xff9d83ed.toInt())
private val tricolor = intArrayOf(0xff6c9cff.toInt(), -1, 0xffff6a73.toInt())

private class LandscapeArt(val scene: Ambience, val palette: Landscape, val compact: Boolean) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val event = scene.celebration
    private val lights = if (event == Celebration.BASTILLE_DAY) tricolor else festive
    private val artHeight = if (compact) 135f else 380f
    private val horizon = artHeight * .54f
    private val sky = LinearGradient(0f, 0f, 0f, horizon, palette.sky, palette.horizon, Shader.TileMode.CLAMP)

    private fun Canvas.disc(x: Float, y: Float, r: Float, color: Int) {
        paint.color = color
        drawCircle(x, y, r, paint)
    }

    private inline fun Canvas.shape(color: Int, build: Path.() -> Unit) {
        path.rewind()
        path.build()
        paint.color = color
        drawPath(path, paint)
    }

    fun draw(c: Canvas, width: Float, pixels: Float) = with(c) {
        save()
        scale(width / 380f, pixels / artHeight)
        paint.shader = sky
        drawRect(0f, 0f, 380f, horizon, paint)
        paint.shader = null
        val y = if (compact) 36f else if (scene.night) 93f else {
            val t = (scene.minute - scene.season.sunrise).toFloat() / (scene.season.sunset - scene.season.sunrise)
            168f - 85f * sin(t * PI).toFloat()
        }
        val r = if (compact) 19f else 29f
        disc(315f, y, r * 1.35f, 0x35fff9bc)
        disc(315f, y, r, 0xffffef9a.toInt())
        if (scene.night) {
            paint.shader = sky
            drawCircle(327f, y - r * .38f, r * .9f, paint)
            paint.shader = null
            repeat(36) { disc((it * 101 % 380).toFloat(), (it * 47 % horizon), 1.2f, -1) }
        } else {
            repeat(3) { i ->
                val x = 25f + i * 139f
                val cy = horizon * (.39f + i % 2 * .25f)
                shape(0xaaffffff.toInt()) {
                    moveTo(x - 45, cy)
                    quadTo(x - 29, cy - 19, x - 15, cy - 11)
                    quadTo(x, cy - 47, x + 23, cy - 9)
                    quadTo(x + 38, cy - 10, x + 45, cy)
                }
            }
        }
        save()
        translate(0f, horizon)
        if (compact) scale(1f, .53f)
        terrain(this)
        restore()
        shape(palette.sea) {
            moveTo(0f, horizon)
            rQuadTo(83f, -13f, 184f, 0f)
            rQuadTo(85f, 12f, 196f, -2f)
            lineTo(380f, artHeight)
            lineTo(0f, artHeight)
        }
        paint.color = 0x7affffff
        repeat(13) {
            val x = (it * 87 % 380).toFloat()
            val cy = horizon + artHeight * (.04f + it * 17 % 28 / 100f)
            drawRoundRect(x, cy, x + 22 + it % 4 * 6, cy + 2.6f, 2f, 2f, paint)
        }
        shape(palette.shore) {
            moveTo(0f, artHeight * .87f)
            cubicTo(106f, artHeight * .78f, 243f, artHeight * .99f, 380f, artHeight * .86f)
            lineTo(380f, artHeight)
            lineTo(0f, artHeight)
        }
        decorations(this)
        restore()
    }

    private fun terrain(c: Canvas) = with(c) {
        val green = 0xff127463.toInt()
        when (scene.season) {
            Season.WINTER -> {
                repeat(6) {
                    val x = it * 80f
                    val y = -64f + it % 3 * 13
                    shape(0xff81acc9.toInt()) { moveTo(x - 80, 6f); lineTo(x, y); lineTo(x + 80, 6f) }
                    shape(-1) { moveTo(x - 20, y * .75f); lineTo(x, y); lineTo(x + 20, y * .75f); lineTo(x + 4, y * .82f); lineTo(x - 3, y * .69f) }
                }
                repeat(15) { pine(it * 28f, 4f, .55f + it % 4 * .11f, false) }
            }
            Season.SPRING, Season.AUTUMN -> {
                val spring = scene.season == Season.SPRING
                val foliage = if (spring) 0xffffacbc.toInt() else 0xfff3813c.toInt()
                val shade = if (scene.night) .52f else .10f
                shape(palette.shore) {
                    moveTo(0f, -15f)
                    cubicTo(77f, -82f, 230f, 34f, 380f, -41f)
                    lineTo(380f, 8f)
                    lineTo(0f, 8f)
                }
                repeat(13) {
                    val x = it * 32f
                    val y = -22f - it % 4 * 7f
                    paint.color = 0xff75434a.toInt()
                    drawRect(x - 2, y, x + 2, 5f, paint)
                    disc(x, y, 15f + it % 3 * 2, ColorUtils.blendARGB(foliage, palette.sky, shade + it % 3 * .1f))
                }
            }
            Season.SUMMER -> {
                repeat(2) {
                    save()
                    if (it == 1) { translate(380f, 0f); scale(-.74f, .74f) }
                    shape(0xff905442.toInt()) { moveTo(3f, 4f); quadTo(4f, -56f, 29f, -86f); quadTo(9f, -42f, 16f, 5f) }
                    translate(29f, -86f)
                    repeat(7) {
                        rotate(51f)
                        shape(green) { moveTo(0f, 0f); quadTo(28f, -27f, 53f, 9f); quadTo(26f, -4f, 0f, 0f) }
                    }
                    restore()
                }
            }
        }
    }

    private fun Canvas.pine(x: Float, y: Float, scale: Float, decorated: Boolean) {
        save()
        translate(x, y)
        scale(scale, scale)
        repeat(3) {
            val w = 22f - it * 4
            val top = -34f - it * 14
            shape(if (decorated) 0xff06755a.toInt() else 0xff174456.toInt()) {
                moveTo(-w, top + 36); lineTo(0f, top); lineTo(w, top + 36)
            }
            if (!decorated) shape(-1) {
                moveTo(-w * .54f, top + 20); lineTo(0f, top); lineTo(w * .54f, top + 20); lineTo(0f, top + 14)
            }
        }
        if (decorated) {
            repeat(11) { disc((it * 13 % 21) - 10f, -6f - it * 4f, 2.1f, festive[it % 4]) }
            disc(0f, -61f, 5f, festive[1])
        }
        restore()
    }

    private fun decorations(c: Canvas) = with(c) {
        val base = if (compact) 88f else 296f
        when (event) {
            Celebration.CHRISTMAS -> pine(17f, base, if (compact) 1f else 2f, true)
            Celebration.BIRTHDAY -> repeat(3) {
                val x = 14f + it * 18
                val y = if (compact) 48f else 96f
                paint.color = -1
                paint.strokeWidth = 1.3f
                drawLine(x, y, 27f, y + 74, paint)
                paint.color = festive[it]
                drawOval(x - 14, y - 19 + it % 2 * 17, x + 14, y + 19 + it % 2 * 17, paint)
            }
            Celebration.EASTER -> repeat(3) {
                val x = 16f + it * 20
                paint.color = festive[3 - it]
                drawOval(x - 12, base - 3, x + 12, base + 29, paint)
                repeat(3) { disc(x - 7 + it * 7, base + 13 + it % 2 * 4, 2.6f, -1) }
            }
            Celebration.HALLOWEEN -> {
                paint.color = 0xff358656.toInt()
                drawRect(22f, base - 17, 28f, base, paint)
                repeat(3) { disc(14f + it * 11, base + 8, 15f, 0xffff8530.toInt()) }
                repeat(2) { disc(17f + it * 16, base + 4, 3f, 0xff27183a.toInt()) }
                drawArc(13f, base + 7, 37f, base + 18, 0f, 180f, true, paint)
                repeat(4) {
                    save()
                    translate(145f + it * 44, if (compact) 54f else 88f + it % 2 * 23)
                    shape(0xff241934.toInt()) {
                        moveTo(-18f, -8f); quadTo(-5f, -7f, 0f, 0f); quadTo(5f, -8f, 18f, -9f)
                        lineTo(12f, 3f); lineTo(6f, 1f); lineTo(0f, 8f); lineTo(-6f, 1f); lineTo(-12f, 3f)
                    }
                    restore()
                }
            }
            else -> Unit
        }
        if (event == Celebration.CHRISTMAS || event == Celebration.BASTILLE_DAY || event == Celebration.BIRTHDAY) {
            save()
            translate(0f, if (compact) 4f else 50f)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.6f
            shape(0xff173553.toInt()) { moveTo(0f, 0f); quadTo(190f, 48f, 380f, 0f) }
            paint.style = Paint.Style.FILL
            repeat(16) {
                val t = (it + .5f) / 16
                val x = t * 380
                val y = 96 * t * (1 - t)
                val color = lights[it % lights.size]
                if (event == Celebration.CHRISTMAS) {
                    disc(x, y + 5, 10f, ColorUtils.setAlphaComponent(color, 72))
                    disc(x, y + 5, 5f, color)
                } else shape(color) { moveTo(x - 9, y); lineTo(x + 9, y); lineTo(x, y + 15) }
            }
            restore()
        }
    }

    fun particles(c: Canvas, width: Float, pixels: Float, phase: Float) = with(c) {
        save()
        scale(width / 380f, pixels / artHeight)
        if (event == Celebration.NEW_YEAR || event == Celebration.BASTILLE_DAY) {
            repeat(3) { burst ->
                val t = (phase * 5 + burst * .33f) % 1f
                save()
                translate(40f + burst * 148, if (compact) 54f else 109f - burst % 2 * 13)
                paint.strokeWidth = 2.2f
                repeat(16) {
                    rotate(22.5f)
                    paint.color = ColorUtils.setAlphaComponent(if (it % 2==0) -1 else lights[burst], (255 * (1 - t * t)).toInt())
                    drawLine(0f, 32 * t, 0f, 43 * t + 6, paint)
                }
                restore()
            }
        }
        repeat(if (compact) 7 else 22) {
            save()
            val x = (it * 101 % 380) + 10f * sin((phase * 2 * PI + it)).toFloat()
            val y = ((phase * (1 + it % 2) + it * .37f) % 1) * (artHeight + 24) - 12
            translate(x, y)
            rotate(phase * 360 + it * 57)
            when (event) {
                Celebration.VALENTINE -> shape(0xffff6284.toInt()) {
                    moveTo(0f, 7f); cubicTo(-18f, -5f, -6f, -11f, 0f, -5f); cubicTo(6f, -11f, 18f, -5f, 0f, 7f)
                }
                Celebration.NEW_YEAR, Celebration.BASTILLE_DAY, Celebration.BIRTHDAY -> {
                    paint.color = lights[it % lights.size]
                    drawRect(-2f, -4f, 2f, 4f, paint)
                }
                else -> when (scene.season) {
                    Season.WINTER -> disc(0f, 0f, 1.5f + it % 3, -1)
                    Season.SPRING, Season.AUTUMN -> {
                        paint.color = if (scene.season == Season.SPRING) 0xffff99bc.toInt() else 0xffee7331.toInt()
                        drawOval(-3f, -7f, 3f, 7f, paint)
                    }
                    Season.SUMMER -> Unit
                }
            }
            restore()
        }
        restore()
    }
}
