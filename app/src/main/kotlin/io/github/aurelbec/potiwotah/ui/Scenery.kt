package io.github.aurelbec.potiwotah.ui

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aurelbec.potiwotah.domain.*
import io.github.aurelbec.potiwotah.ui.theme.inkOn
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
        return Landscape(
            mix(sky, other.sky, t), mix(horizon, other.horizon, t), mix(sea, other.sea, t), mix(shore, other.shore, t),
        )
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

/** Les couleurs des onglets posés sur la mer : leur texte et la pastille de l'onglet ouvert. */
internal data class TabColors(val content: Color, val indicator: Color)

internal fun Landscape.tabs(): TabColors {
    val content = inkOn(Color(sea))
    val indicator = if (content == Color.White) mix(sea, 0xff000000.toInt(), .28f) else mix(sea, -1, .5f)
    return TabColors(content, Color(indicator))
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
internal fun Scenery(scene: Ambience, living: Boolean, modifier: Modifier, compact: Boolean = false) {
    val art = remember(scene, compact, living) { LandscapeArt(scene, scene.landscape(), compact, living) }
    val time = sceneryTime(living)
    Canvas(modifier.clipToBounds()) {
        drawIntoCanvas { art.draw(it.nativeCanvas, size.width, size.height, time.value) }
    }
}

/** La marée, partagée par les trois onglets pour que la mer passe de l'un à l'autre sans saut. */
@Stable
internal class Tide(low: Float, val time: State<Float>) {
    /** La hauteur de la mer depuis le bas de l'écran, en pixels. */
    val level = Animatable(low)

    /** La hauteur voulue par l'accueil, une fois ses contenants placés. */
    var home by mutableStateOf<Float?>(null)
    var settled = false
}

/** Sur l'accueil, la mer monte au niveau des contenants. Ailleurs, elle reste à [low], celui des onglets. */
@Composable
internal fun rememberTide(atHome: Boolean, low: Dp, living: Boolean): Tide {
    val bottom = with(LocalDensity.current) { low.toPx() }
    val time = sceneryTime(living)
    val tide = remember(time) { Tide(bottom, time) }
    val target = if (atHome) tide.home else bottom
    LaunchedEffect(tide, target) {
        if (target == null) return@LaunchedEffect
        // À l'ouverture de l'appli, la mer est déjà en place.
        if (living && tide.settled) tide.level.animateTo(target, tween(900)) else tide.level.snapTo(target)
        tide.settled = true
    }
    return tide
}

/** La mer du bas de l'écran. [beach] mouille le sable devant elle ; sur une page, il n'y a pas de sable. */
@Composable
internal fun Sea(tide: Tide, beach: Boolean, modifier: Modifier) {
    val scene = LocalAmbiences.current.scenery ?: return
    val art = remember(scene) { LandscapeArt(scene, scene.landscape(), compact = false, living = true) }
    Canvas(modifier) {
        drawIntoCanvas {
            art.drawSea(it.nativeCanvas, size.width, size.height, density, tide.level.value, tide.time.value, beach)
        }
    }
}

/** Les nuages ou les étoiles seuls, pour animer le décor classique. */
@Composable
internal fun LivingSky(night: Boolean, modifier: Modifier) {
    val art = remember(night) {
        val scene = Ambience(Season.SUMMER, if (night) 0 else 720, null)
        LandscapeArt(scene, scene.landscape(), compact = false, living = true)
    }
    val time = sceneryTime(true)
    Canvas(modifier.clipToBounds()) {
        drawIntoCanvas { art.drawSky(it.nativeCanvas, size.width, size.height, time.value) }
    }
}

/** L'heure du décor en secondes. Un décor figé garde un instant où les feux d'artifice sont ouverts. */
@Composable
private fun sceneryTime(living: Boolean): State<Float> {
    if (!living) return remember { mutableFloatStateOf(5.2f) }
    // shortcut: le décor saute une fois par heure, à revoir si l'accueil reste affiché si longtemps.
    val seconds = rememberInfiniteTransition(label = "Décor").animateFloat(
        0f, 3600f, infiniteRepeatable(tween(3_600_000, easing = LinearEasing)), label = "Secondes",
    )
    // 30 images par seconde suffisent à ces mouvements lents et ménagent la batterie.
    return remember(seconds) { derivedStateOf { floor(seconds.value * 30) / 30 } }
}

private const val TAU = (2 * PI).toFloat()
private const val HALF_TURN = PI.toFloat()
private const val GUST_PERIOD = 9f

private val festive = intArrayOf(0xffff686e.toInt(), 0xffffc343.toInt(), 0xff75e5c4.toInt(), 0xff9d83ed.toInt())
private val tricolor = intArrayOf(0xff6c9cff.toInt(), -1, 0xffff6a73.toInt())
private val deadLeaves = intArrayOf(0xffee7331.toInt(), 0xffc9482e.toInt(), 0xfff2b33d.toInt())
private val ink = 0xff172e50.toInt()

private fun wrap(value: Float, size: Float) = value.mod(size)
private fun tint(color: Int, alpha: Float) =
    ColorUtils.setAlphaComponent(color, (255 * alpha).toInt().coerceIn(0, 255))

/** Le mélange de deux couleurs ARGB, sans dépendre d'Android pour rester testable. */
private fun mix(a: Int, b: Int, t: Float): Int {
    fun channel(shift: Int): Int {
        val from = a ushr shift and 0xff
        return (from + ((b ushr shift and 0xff) - from) * t).toInt() shl shift
    }
    return channel(24) or channel(16) or channel(8) or channel(0)
}

/** Un tirage de 0 à 1, toujours le même pour une même graine. */
internal fun scatter(seed: Int): Float {
    var h = (seed + 1) * 374761393
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 0xffff) / 65536f
}

/** L'éclat d'une ampoule, de 0 à 1 : chacune change d'état au hasard et à son propre rythme, en fondu. */
internal fun bulbGlow(time: Float, bulb: Int): Float {
    val period = .9f + .9f * scatter(bulb)
    val turn = time / period + scatter(bulb + 500)
    val step = floor(turn).toInt()
    fun lit(n: Int) = if (scatter(bulb * 977 + n) > .4f) 1f else 0f
    val fade = ((turn - step) * period / .25f).coerceAtMost(1f)
    return lit(step - 1) + (lit(step) - lit(step - 1)) * fade
}

/** Une bourrasque de 3 s toutes les 9 s. */
private fun gust(time: Float): Float {
    val p = (wrap(time, GUST_PERIOD) - 4) / 3
    return if (p > 0 && p < 1) sin(p * HALF_TURN).pow(2) else 0f
}

/** Le chemin parcouru dans les bourrasques : il ne recule jamais, donc les feuilles non plus. */
internal fun gustTravel(time: Float): Float {
    val p = ((wrap(time, GUST_PERIOD) - 4) / 3).coerceIn(0f, 1f)
    return floor(time / GUST_PERIOD) + p - sin(TAU * p) / TAU
}

/** Une fusée monte pendant 28 % de son cycle, puis [open] va de 0 à 1 pendant qu'elle éclate. */
internal class Burst(t: Float, i: Int, compact: Boolean, lights: IntArray) {
    private val turn = t / 3.6f + i / 3f
    val progress = turn - floor(turn)
    val open = (progress - .28f) / .72f
    val seed = floor(turn).toInt() * 3 + i
    val x = 40 + i * 148 + (scatter(seed) - .5f) * 46
    val y = if (compact) 28 + scatter(seed + 50) * 20 else 88 + scatter(seed + 50) * 40
    val size = (38 + 14 * scatter(seed + 7)) * if (compact) .6f else 1f
    val color = lights[seed % lights.size]
    val fall = 20 * open * open
    val flashY = y + .85f * fall
    val brightness = if (open < 0) 0f else (1 - open).pow(2)

    // Les surfaces proches de la verticale de la fusée prennent sa couleur.
    fun reflection(atX: Float): Float =
        brightness * (1 - abs(atX - x) / 154f).coerceAtLeast(0f)
}

/** Le dessin garde ses proportions sur une grille de 380 de large. Les animaux et le traîneau évitent les bandeaux. */
private class LandscapeArt(val scene: Ambience, val palette: Landscape, val compact: Boolean, val living: Boolean) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val path = Path()
    private val glows = HashMap<Int, RadialGradient>()
    private val event = scene.celebration
    private val lights = if (event == Celebration.BASTILLE_DAY) tricolor else festive
    private val party = event == Celebration.NEW_YEAR || event == Celebration.BASTILLE_DAY || event == Celebration.BIRTHDAY
    private val fireworks = event == Celebration.NEW_YEAR || event == Celebration.BASTILLE_DAY
    private val visitors = living && !compact
    private val artHeight = if (compact) 135f else 380f
    private val horizon = artHeight * .54f
    private val base = if (compact) 88f else 296f
    private val sky = LinearGradient(0f, 0f, 0f, horizon, palette.sky, palette.horizon, Shader.TileMode.CLAMP)

    // Les plans de sol éloignés prennent la teinte de l'horizon.
    private val far = mix(mix(palette.shore, palette.horizon, .45f), ink, .08f)
    private val middle = mix(mix(palette.shore, palette.horizon, .22f), ink, .04f)

    private fun wind(t: Float, x: Float) =
        if (!living) 0f else .3f * sin(t * 1.3f - x * .012f) + .15f * sin(t * 2.7f - x * .03f) + 1.1f * gust(t - x * .004f)

    private fun bulb(t: Float, i: Int) = if (living) bulbGlow(t, i) else 1f

    private fun Canvas.disc(x: Float, y: Float, r: Float, color: Int) {
        paint.color = color
        drawCircle(x, y, r, paint)
    }

    private fun Canvas.oval(x: Float, y: Float, rx: Float, ry: Float, color: Int) {
        paint.color = color
        drawOval(x - rx, y - ry, x + rx, y + ry, paint)
    }

    private inline fun Canvas.shape(color: Int, build: Path.() -> Unit) {
        path.rewind()
        path.build()
        paint.color = color
        drawPath(path, paint)
    }

    private inline fun Canvas.line(color: Int, width: Float, build: Path.() -> Unit) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        shape(color, build)
        paint.style = Paint.Style.FILL
    }

    /** Dessine autour de ([x], [y]), avec un angle en radians. */
    private inline fun Canvas.at(x: Float, y: Float, angle: Float = 0f, sx: Float = 1f, sy: Float = sx, draw: () -> Unit) {
        save()
        translate(x, y)
        rotate(angle * 360 / TAU)
        scale(sx, sy)
        draw()
        restore()
    }

    private fun Canvas.halo(x: Float, y: Float, r: Float, color: Int, alpha: Float, ry: Float = r) {
        if (alpha <= 0) return
        at(x, y, sx = r, sy = ry) {
            paint.color = tint(color, alpha)
            paint.shader = glows.getOrPut(color) {
                RadialGradient(0f, 0f, 1f, color, tint(color, 0f), Shader.TileMode.CLAMP)
            }
            drawCircle(0f, 0f, 1f, paint)
            paint.shader = null
        }
    }

    private inline fun Canvas.scaled(width: Float, pixels: Float, draw: () -> Unit) {
        save()
        scale(width / 380f, pixels / artHeight)
        draw()
        restore()
    }

    fun drawSky(c: Canvas, width: Float, pixels: Float, t: Float) = c.scaled(width, pixels) { c.starsOrClouds(t) }

    fun draw(c: Canvas, width: Float, pixels: Float, t: Float) = c.scaled(width, pixels) {
        val bursts = if (fireworks) List(3) { Burst(t, it, compact, lights) } else emptyList()
        c.heavens(t)
        c.at(0f, horizon, sy = if (compact) .53f else 1f) { c.terrain(t, if (living) bursts else emptyList()) }
        // Une lueur rasante sur les cimes, derrière le sol et les personnages.
        for (burst in bursts) if (living && burst.brightness > 0) {
            c.halo(burst.x, horizon - 40, 122f, burst.color, .24f * burst.brightness, ry = 52f)
        }
        c.beach(t)
        if (compact) {
            c.wetSand(380f, artHeight * .8f, artHeight, .55f, t)
            c.surf(380f, artHeight * .8f, artHeight, .55f, t)
        }
        if (visitors && event == null) c.shoreVisitors(t)
        c.decorations(t)
        if (event == Celebration.CHRISTMAS || event == Celebration.BASTILLE_DAY || event == Celebration.BIRTHDAY) c.garland(t)
        bursts.forEach { c.rocket(t, it) }
        if (scene.season != Season.SUMMER || event != null) c.particles(t)
    }

    /** La mer de l'écran, dessinée en dp pour garder la même houle sur tous les écrans. */
    fun drawSea(c: Canvas, width: Float, height: Float, density: Float, level: Float, t: Float, beach: Boolean) =
        c.at(0f, 0f, sx = density) {
            val w = width / density
            val bottom = height / density
            val y = bottom - level / density
            if (beach) c.wetSand(w, y, bottom, 1f, t)
            c.floaters(w, y, t)
            c.surf(w, y, bottom, 1f, t)
            // Les reflets restent près des bords pour ne pas gêner la lecture.
            repeat(((bottom - y) / 26).toInt()) {
                val drift = sin(t * .8f + it * 1.9f)
                val x = (if (it % 2 == 1) 8f else w - 34) + 5 * drift
                paint.color = tint(-1, .34f + .12f * drift)
                c.drawRoundRect(x, y + 28 + it * 26, x + 16 + it % 3 * 6, y + 30.6f + it * 26, 1.3f, 1.3f, paint)
            }
        }

    private fun Canvas.heavens(t: Float) {
        paint.color = -1
        paint.shader = sky
        // La plage descend un peu sous l'horizon : le ciel déborde pour ne pas laisser de trou.
        drawRect(0f, 0f, 380f, horizon + 14, paint)
        paint.shader = null
        val y = if (compact) 36f else if (scene.night) 93f else {
            val day = (scene.minute - scene.season.sunrise).toFloat() / (scene.season.sunset - scene.season.sunrise)
            168f - 85f * sin(day * HALF_TURN)
        }
        val r = if (compact) 19f else 29f
        disc(315f, y, r * 1.35f, 0x35fff9bc)
        disc(315f, y, r, 0xffffef9a.toInt())
        if (scene.night) {
            paint.color = -1
            paint.shader = sky
            drawCircle(327f, y - r * .38f, r * .9f, paint)
            paint.shader = null
        }
        starsOrClouds(t)
        if (!visitors) return
        if (event == Celebration.CHRISTMAS && scene.night) sleigh(t)
        if (event != null || scene.night) return
        if (scene.season == Season.SUMMER) repeat(2) { i ->
            val flap = .45f + .55f * sin(t * 5 + i * 2) * sin(t * .9f + i).coerceAtLeast(0f)
            bird(wrap(130 + i * 34 + t * 11, 460f) - 40, 84 + i * 15 + 5 * sin(t * .8f + i), 1.1f - i * .25f, flap, -1)
        }
        if (scene.season == Season.AUTUMN) repeat(7) { i ->
            val rank = (i + 1) / 2
            val side = if (i % 2 == 1) 1 else -1
            bird(
                wrap(200 + t * 17, 560f) - 70 - rank * 15, 92 + side * rank * 7 + 3 * sin(t * .9f),
                .62f, .5f + .7f * sin(t * 7 - rank * .7f), ink,
            )
        }
    }

    private fun Canvas.starsOrClouds(t: Float) {
        if (scene.night) {
            repeat(36) { i ->
                val glow = if (living) .5f + .5f * sin(t * (1 + i % 5 * .35f) + i * 2.4f) else .8f
                disc((i * 101 % 380).toFloat(), i * 47 % horizon, .8f + .7f * glow, tint(-1, .3f + .7f * glow))
            }
            if (visitors) shootingStar(t)
        } else repeat(3) { i ->
            val x = if (living) wrap(25 + i * 160 + t * (3 + i), 480f) - 50 else 25f + i * 139
            val y = horizon * (.39f + i % 2 * .25f)
            shape(0xaaffffff.toInt()) {
                moveTo(x - 45, y)
                quadTo(x - 29, y - 19, x - 15, y - 11)
                quadTo(x, y - 47, x + 23, y - 9)
                quadTo(x + 38, y - 10, x + 45, y)
            }
        }
    }

    private fun Canvas.shootingStar(t: Float) {
        val p = wrap(t - 3, 13f) / .9f
        if (p >= 1) return
        val turn = floor((t - 3) / 13).toInt()
        val x = 90 + scatter(turn) * 170 + p * 95
        val y = 62 + scatter(turn + 9) * 20 + p * 34
        paint.shader = LinearGradient(x - 46, y - 16, x, y, 0xffffff, tint(-1, sin(p * HALF_TURN)), Shader.TileMode.CLAMP)
        line(-1, 2.2f) { moveTo(x - 46, y - 16); lineTo(x, y) }
        paint.shader = null
    }

    private fun Canvas.bird(x: Float, y: Float, size: Float, flap: Float, color: Int) = at(x, y, sx = size) {
        line(color, 2f) {
            moveTo(-9f, -5 * flap)
            quadTo(-4f, -6 * flap - 1, 0f, 0f)
            quadTo(4f, -6 * flap - 1, 9f, -5 * flap)
        }
    }

    private fun Canvas.sleigh(t: Float) {
        val p = wrap(t - 2, 22f) / 9
        if (p > 1) return
        repeat(16) { i ->
            val trail = p - (i * 6 + 24) / 560f
            disc(
                -80 + trail * 560, 124 - 20 * sin(trail * HALF_TURN) + 4 * sin(i * 2.3f + t), 1.5f,
                tint(0xffffe27a.toInt(), (1 - i / 16f) * (.5f + .5f * sin(t * 9 + i * 2))),
            )
        }
        val gold = 0xffffd873.toInt()
        val coat = 0xffd63d47.toInt()
        val deer = 0xffc58f60.toInt()
        at(-80 + p * 560, 122 - 20 * sin(p * HALF_TURN), -.12f * cos(p * HALF_TURN)) {
            line(gold, 1f) { moveTo(8f, -2f); lineTo(52f, -3f) }
            shape(0xff8f2b3a.toInt()) {
                moveTo(-16f, -8f); quadTo(-17f, 4f, -7f, 4f); lineTo(7f, 4f)
                quadTo(11f, 3f, 10f, -4f); lineTo(4f, -1f); quadTo(-3f, 0f, -7f, -10f)
            }
            line(gold, 1.5f) { moveTo(-14f, 7f); lineTo(9f, 7f); quadTo(14f, 7f, 14f, 3f) }
            disc(-2f, -7f, 4.6f, coat)
            disc(-1f, -13f, 3f, 0xffffd9bf.toInt())
            shape(coat) { moveTo(-4.5f, -14f); lineTo(2f, -15f); quadTo(-1f, -21f, -7f, -17f) }
            disc(-7f, -17f, 1.4f, -1)
            repeat(2) { i ->
                at(25f + i * 23, 0f, .05f * sin(t * 4 + i)) {
                    val stride = 3 * sin(t * 8 + i * 1.5f)
                    oval(0f, 0f, 7f, 3.3f, deer)
                    line(deer, 1.5f) {
                        moveTo(-5f, 1f); lineTo(-7 - stride, 9f)
                        moveTo(-3f, 1f); lineTo(-5 + stride, 9f)
                        moveTo(4f, 1f); lineTo(6 + stride, 9f)
                        moveTo(5f, 1f); lineTo(8 - stride, 8f)
                        moveTo(5f, -1f); lineTo(9f, -7f)
                    }
                    at(11f, -8f, .3f) { oval(0f, 0f, 3.4f, 2f, deer) }
                    line(deer, 1f) {
                        moveTo(9f, -9f); lineTo(6f, -15f); moveTo(8f, -12f); lineTo(4f, -13f)
                        moveTo(10f, -9f); lineTo(11f, -15f); moveTo(10.5f, -12f); lineTo(13f, -14f)
                    }
                    if (i == 1) {
                        halo(14.5f, -7f, 6f, 0xffff4a4a.toInt(), .9f)
                        disc(14.5f, -7f, 1.3f, 0xffff5a5a.toInt())
                    }
                }
            }
        }
    }

    private fun List<Burst>.litSurface(color: Int, x: Float, strength: Float = 1f): Int {
        var result = color
        for (burst in this) {
            val light = burst.reflection(x)
            if (light > 0) result = mix(result, burst.color, strength * light)
        }
        return result
    }

    private fun Canvas.terrain(t: Float, bursts: List<Burst>) {
        when (scene.season) {
            Season.WINTER -> {
                repeat(6) {
                    val x = it * 80f
                    val y = -64f + it % 3 * 13
                    shape(0xff81acc9.toInt()) { moveTo(x - 80, 6f); lineTo(x, y); lineTo(x + 80, 6f) }
                    shape(bursts.litSurface(-1, x)) { moveTo(x - 20, y * .75f); lineTo(x, y); lineTo(x + 20, y * .75f); lineTo(x + 4, y * .82f); lineTo(x - 3, y * .69f) }
                }
                repeat(15) {
                    val x = it * 28f
                    pine(t, x, 4f, .55f + it % 4 * .11f, false, bursts.litSurface(-1, x, .92f))
                }
            }
            Season.SPRING, Season.AUTUMN -> {
                val foliage = if (scene.season == Season.SPRING) 0xffffacbc.toInt() else 0xfff3813c.toInt()
                val shade = if (scene.night) .52f else .10f
                shape(far) {
                    moveTo(0f, -15f)
                    cubicTo(77f, -82f, 230f, 34f, 380f, -41f)
                    lineTo(380f, 8f)
                    lineTo(0f, 8f)
                }
                repeat(13) {
                    val x = it * 32f
                    val top = -27f - it % 4 * 7f
                    at(x, 5f, wind(t, x) * .14f) {
                        paint.color = 0xff75434a.toInt()
                        drawRect(-2f, top, 2f, 0f, paint)
                        // La cime suit avec un léger retard, sinon l'arbre a l'air rigide.
                        disc(5 * wind(t - .3f, x), top, 15f + it % 3 * 2, mix(foliage, palette.sky, shade + it % 3 * .1f))
                    }
                }
            }
            Season.SUMMER -> repeat(2) { side ->
                val x = side * 380f
                at(x, 0f, sx = if (side == 1) -.74f else 1f, sy = if (side == 1) .74f else 1f) {
                    rotate(wind(t, x) * 2.9f)
                    shape(0xff905442.toInt()) { moveTo(3f, 4f); quadTo(4f, -56f, 29f, -86f); quadTo(9f, -42f, 16f, 5f) }
                    val leaves = bursts.litSurface(0xff127463.toInt(), if (side == 0) 29f else 359f, .65f)
                    translate(29f, -86f)
                    repeat(7) {
                        rotate(51f)
                        at(0f, 0f, .16f * wind(t - .25f - it * .06f, x)) {
                            shape(leaves) { moveTo(0f, 0f); quadTo(28f, -27f, 53f, 9f); quadTo(26f, -4f, 0f, 0f) }
                        }
                    }
                }
            }
        }
    }

    private fun Canvas.pine(t: Float, x: Float, y: Float, size: Float, decorated: Boolean, snow: Int = -1) {
        at(x, y, wind(t, x) * if (decorated) .025f else .1f, size) {
            repeat(3) {
                val w = 22f - it * 4
                val top = -34f - it * 14
                shape(if (decorated) 0xff06755a.toInt() else 0xff174456.toInt()) {
                    moveTo(-w, top + 36); lineTo(0f, top); lineTo(w, top + 36)
                }
                if (!decorated) shape(snow) {
                    moveTo(-w * .54f, top + 20); lineTo(0f, top); lineTo(w * .54f, top + 20); lineTo(0f, top + 14)
                }
            }
            if (decorated) {
                repeat(11) {
                    val color = festive[it % 4]
                    val glow = bulb(t, 100 + it)
                    val bx = it * 13 % 21 - 10f
                    val by = -6f - it * 4
                    halo(bx, by, 6f, color, .6f * glow)
                    disc(bx, by, 2.1f, mix(mix(color, 0xff06755a.toInt(), .5f), color, glow))
                }
                val pulse = if (living) .5f + .5f * sin(t * 1.8f) else .5f
                halo(0f, -63f, 20 + 5 * pulse, 0xffffe27a.toInt(), .45f + .3f * pulse)
                at(0f, -63f, if (living) .07f * sin(t * 1.1f) else 0f, .95f + .1f * pulse) {
                    star(0xffffd84f.toInt())
                }
            }
        }
    }

    private fun Canvas.star(color: Int) = shape(color) {
        repeat(10) {
            val r = if (it % 2 == 0) 9f else 4f
            val angle = it * TAU / 10 - TAU / 4
            if (it == 0) moveTo(r * cos(angle), r * sin(angle)) else lineTo(r * cos(angle), r * sin(angle))
        }
    }

    /** Trois plans de sable, de neige ou d'herbe, de l'horizon jusqu'aux pieds du chat. */
    private fun Canvas.beach(t: Float) {
        shape(far) {
            moveTo(0f, horizon - 1)
            quadTo(95f, horizon - 7, 190f, horizon + 2)
            quadTo(285f, horizon + 11, 380f, horizon - 2)
            lineTo(380f, artHeight)
            lineTo(0f, artHeight)
        }
        shape(middle) {
            moveTo(0f, horizon + artHeight * .1f)
            cubicTo(90f, horizon + artHeight * .02f, 210f, horizon + artHeight * .15f, 380f, horizon + artHeight * .06f)
            lineTo(380f, artHeight)
            lineTo(0f, artHeight)
        }
        repeat(if (compact) 5 else 11) {
            val x = it * 87f % 380
            val y = horizon + artHeight * (.12f + it * 7 % 11 / 60f)
            line(mix(middle, ink, .16f), 1.8f) {
                moveTo(x, y)
                quadTo(x + 9, y - 4, x + 18, y)
                quadTo(x + 27, y + 4, x + 36, y)
            }
        }
        // Le premier plan a la couleur du fond des commandes : le sol continue sans couture sous le décor.
        shape(palette.shore) {
            moveTo(0f, artHeight * .8f)
            cubicTo(106f, artHeight * .72f, 243f, artHeight * .92f, 380f, artHeight * .79f)
            lineTo(380f, artHeight)
            lineTo(0f, artHeight)
        }
        if (!compact && event == null) seasonalFinds(t)
    }

    private fun Canvas.seasonalFinds(t: Float) {
        when (scene.season) {
            Season.WINTER -> at(216f, 292f, sx = .95f) {
                val scarf = 0xffff686e.toInt()
                line(0xff75434a.toInt(), 2f) {
                    moveTo(-12f, -24f); lineTo(-25f, -33f)
                    moveTo(12f, -24f); lineTo(25f, -33f)
                }
                disc(0f, -8f, 15f, -1)
                disc(0f, -28f, 11f, -1)
                disc(0f, -43f, 8f, -1)
                disc(-3f, -45f, 1.2f, ink)
                disc(3f, -45f, 1.2f, ink)
                shape(0xffff8530.toInt()) { moveTo(0f, -43f); lineTo(9f, -41f); lineTo(0f, -40f) }
                line(scarf, 3.5f) { moveTo(-8f, -36f); quadTo(0f, -32f, 8f, -36f); moveTo(5f, -35f); lineTo(8f, -25f) }
                disc(0f, -27f, 1.3f, ink)
                disc(0f, -21f, 1.3f, ink)
            }
            Season.SPRING -> repeat(9) { i ->
                val x = floatArrayOf(18f, 38f, 232f, 250f, 266f, 12f, 245f, 368f, 30f)[i]
                val y = floatArrayOf(262f, 280f, 268f, 292f, 276f, 318f, 322f, 262f, 345f)[i]
                val petals = intArrayOf(0xffff8fb0.toInt(), -1, 0xffb79bf0.toInt())[i % 3]
                at(x, y, wind(t, x) * .25f, .8f + i % 3 * .15f) {
                    line(0xff4d9a5b.toInt(), 2f) { moveTo(0f, 0f); lineTo(0f, -13f) }
                    repeat(5) { disc(4.2f * cos(it * TAU / 5), -16 + 4.2f * sin(it * TAU / 5), 3.3f, petals) }
                    disc(0f, -16f, 2.5f, 0xffffd84f.toInt())
                }
            }
            Season.SUMMER -> {
                val shell = 0xfffff1df.toInt()
                at(216f, 330f, .3f) { star(0xffff947e.toInt()) }
                at(22f, 330f, -.25f, .95f) {
                    shape(shell) {
                        moveTo(0f, 0f); cubicTo(-13f, -3f, -11f, -15f, 0f, -15f); cubicTo(11f, -15f, 13f, -3f, 0f, 0f)
                    }
                    line(0xffe0a98f.toInt(), 1.2f) {
                        for (x in intArrayOf(-6, 0, 6)) { moveTo(0f, -1f); lineTo(x.toFloat(), if (x == 0) -14f else -12f) }
                    }
                }
                at(218f, 272f, .06f, .8f) {
                    shape(0xffd9553f.toInt()) { moveTo(-15f, 0f); lineTo(-11f, -20f); lineTo(11f, -20f); lineTo(15f, 0f) }
                    line(shell, 2.5f) { moveTo(-12.5f, -12f); lineTo(12.5f, -12f) }
                    line(ink, 1.5f) { moveTo(-11f, -20f); quadTo(0f, -36f, 11f, -20f) }
                }
            }
            Season.AUTUMN -> {
                repeat(9) { i ->
                    val x = floatArrayOf(14f, 30f, 44f, 236f, 252f, 268f, 244f, 20f, 262f)[i]
                    val y = floatArrayOf(300f, 312f, 298f, 300f, 312f, 298f, 330f, 340f, 322f)[i]
                    at(x, y, i.toFloat()) { oval(0f, 0f, 8f, 3.6f, deadLeaves[i % 3]) }
                }
                at(218f, 288f, sx = 1.05f) {
                    shape(0xfffff1df.toInt()) {
                        moveTo(-4f, 0f); quadTo(-3f, -10f, -4f, -14f); lineTo(4f, -14f); quadTo(3f, -10f, 4f, 0f)
                    }
                    shape(deadLeaves[1]) {
                        moveTo(-14f, -12f); quadTo(-12f, -28f, 0f, -28f); quadTo(12f, -28f, 14f, -12f)
                    }
                    disc(-5f, -19f, 2f, -1)
                    disc(4f, -22f, 2.3f, -1)
                    disc(7f, -15f, 1.5f, -1)
                }
            }
        }
    }

    private fun crest(x: Float, t: Float) = 4 * sin(x * .026f + t * .9f) + 1.6f * sin(x * .06f - t * .6f)

    /** Une nappe d'eau dont la crête ondule autour de [y], jusqu'à [bottom]. */
    private fun Canvas.wave(width: Float, y: Float, bottom: Float, size: Float, t: Float, color: Int) = shape(color) {
        moveTo(0f, bottom)
        for (step in 0..ceil(width / 10).toInt()) lineTo(step * 10f, y + size * crest(step * 10f, t))
        lineTo(width, bottom)
    }

    private fun Canvas.wetSand(width: Float, y: Float, bottom: Float, size: Float, t: Float) {
        val reach = 13 + 3 * sin(t * .7f).coerceAtLeast(0f)
        wave(width, y - reach * size, bottom, size, t, mix(palette.shore, ink, .14f))
    }

    /** L'écume, l'eau peu profonde puis la mer. */
    private fun Canvas.surf(width: Float, y: Float, bottom: Float, size: Float, t: Float) {
        wave(width, y + (1.2f * sin(t * .7f) - 4) * size, bottom, size, t, tint(-1, .75f))
        wave(width, y, bottom, size, t, mix(palette.sea, -1, .28f))
        wave(width, y + 9 * size, bottom, size, t, palette.sea)
    }

    /** Ce qui flotte sur la crête, à moitié caché par la première vague. */
    private fun Canvas.floaters(width: Float, y: Float, t: Float) {
        fun float(start: Float, speed: Float, size: Float, sink: Float = 0f, draw: () -> Unit) {
            val x = wrap(start + t * speed, width + 80) - 40
            at(x, y - 5 + sink + crest(x, t), .1f * cos(x * .026f + t * .9f), size, draw = draw)
        }
        when (scene.season) {
            Season.WINTER -> repeat(2) { i ->
                float(70f + i * 215, 2f, .9f) {
                    shape(-1) { moveTo(-20f, 4f); lineTo(-15f, -7f); lineTo(-3f, -10f); lineTo(12f, -6f); lineTo(19f, 4f) }
                    shape(0xffc6e3f3.toInt()) { moveTo(-20f, 4f); lineTo(19f, 4f); lineTo(14f, 9f); lineTo(-16f, 9f) }
                }
            }
            Season.SPRING -> repeat(4) { i ->
                float(30f + i * 105, 3f, 1f, sink = 2f) { oval(0f, 0f, 6f, 3f, if (i % 2 == 1) 0xffffb3cc.toInt() else -1) }
            }
            Season.SUMMER -> float(250f, 5f, .5f) {
                shape(0xffa14e3e.toInt()) { moveTo(-22f, 0f); lineTo(22f, 0f); lineTo(13f, 11f); lineTo(-13f, 11f) }
                shape(0xfffff8e0.toInt()) { moveTo(-2f, -42f); lineTo(-2f, -3f); lineTo(-21f, -3f) }
                shape(0xffff7661.toInt()) { moveTo(2f, -36f); lineTo(2f, -3f); lineTo(20f, -3f) }
                if (scene.night) {
                    halo(17f, -5f, 26f, 0xffffd873.toInt(), .75f + .1f * sin(t * 6))
                    disc(17f, -5f, 2.6f, 0xfffff1b8.toInt())
                }
            }
            Season.AUTUMN -> repeat(3) { i ->
                float(40f + i * 140, 4f, 1f, sink = 2f) {
                    shape(deadLeaves[i]) { moveTo(-11f, 0f); quadTo(0f, -9f, 12f, -1f); quadTo(0f, 7f, -11f, 0f) }
                    line(0xff75434a.toInt(), 1f) { moveTo(-14f, 1f); lineTo(8f, -1f) }
                }
            }
        }
    }

    private fun Canvas.shoreVisitors(t: Float) {
        if (scene.season == Season.SPRING && !scene.night) {
            val x = 190 + 150 * sin(t * .31f) + 12 * sin(t * 1.9f)
            val y = 175 + 80 * sin(t * .43f + 1) + 9 * sin(t * 2.7f)
            val flap = .3f + .7f * abs(sin(t * 8))
            at(x, y, .3f * cos(t * .31f), 1.15f) {
                for (side in intArrayOf(-1, 1)) at(0f, 0f, sx = side * flap, sy = 1f) {
                    at(6f, -4f, -.6f) { oval(0f, 0f, 6.5f, 5f, 0xffff8a4c.toInt()) }
                    at(5f, 4f, .5f) { oval(0f, 0f, 4.5f, 3.6f, 0xffffc343.toInt()) }
                    disc(7f, -5f, 1.6f, -1)
                }
                line(ink, 1.8f) { moveTo(0f, -5f); lineTo(0f, 6f) }
                line(ink, .8f) { moveTo(-3f, -10f); lineTo(0f, -5f); lineTo(3f, -10f) }
            }
        }
        if (scene.season == Season.SUMMER && scene.night) repeat(10) { i ->
            val x = wrap(i * 83 + 14 * sin(t * .5f + i * 2), 380f)
            val y = 235 + i * 37 % 110 + 11 * sin(t * .7f + i)
            val glow = sin(t * 1.1f + i * 2.2f).coerceAtLeast(0f).pow(1.5f)
            halo(x, y, 13f, 0xfff8ff8a.toInt(), .7f * glow)
            disc(x, y, 1.9f, tint(0xfffdffcd.toInt(), glow))
        }
    }

    private fun Canvas.decorations(t: Float) {
        when (event) {
            Celebration.CHRISTMAS -> pine(t, 17f, base, if (compact) 1f else 2f, true)
            Celebration.BIRTHDAY -> repeat(3) {
                val pull = if (living) 1f else 0f
                val sway = sin(t * .9f + it * 2)
                val x = 14f + it * 18 + pull * (6 * wind(t - it * .15f, 0f) + 3 * sway)
                val top = if (compact) 48f else 96f
                val y = top + it % 2 * 17 + pull * 4 * sin(t * 1.3f + it * 2)
                line(-1, 1.3f) { moveTo(x, y + 17); quadTo((x + 27) / 2 + pull * 5 * sin(t + it), y + 45, 27f, top + 74) }
                at(x, y, pull * .1f * sway) { oval(0f, 0f, 14f, 19f, festive[it]) }
                at(x - 5, y - 7, .4f) { oval(0f, 0f, 3f, 5f, 0x73ffffff) }
            }
            Celebration.EASTER -> {
                if (visitors) bunny(t)
                repeat(3) {
                    val p = wrap(t - 1 - it * .7f, 5.5f) / 1.1f
                    val wobble = if (living && p < 1) .24f * sin(p * 3 * TAU) * sin(p * HALF_TURN) else 0f
                    at(16f + it * 20, base + 29, wobble) {
                        oval(0f, -16f, 12f, 16f, festive[3 - it])
                        repeat(3) { dot -> disc(-7f + dot * 7, -16f + dot % 2 * 4, 2.6f, -1) }
                    }
                }
            }
            Celebration.HALLOWEEN -> {
                val candle = if (living) .78f + .13f * sin(t * 7.3f) + .09f * sin(t * 12.7f) else .78f
                halo(25f, base + 8, 58 + 6 * candle, 0xffffa63d.toInt(), .55f * candle)
                paint.color = 0xff358656.toInt()
                drawRect(22f, base - 17, 28f, base, paint)
                repeat(3) { disc(14f + it * 11, base + 8, 15f, 0xffff8530.toInt()) }
                val face = mix(0xffff9d2e.toInt(), 0xfffff2a0.toInt(), candle)
                repeat(2) { disc(17f + it * 16, base + 4, 3f, face) }
                drawArc(13f, base + 7, 37f, base + 18, 0f, 180f, true, paint)
                repeat(4) {
                    val flap = if (living) .4f + .75f * sin(t * 10 + it * 1.7f) else 1f
                    val x = if (living) wrap(145 + it * 44 + t * (15 + it * 5), 450f) - 35 else 145f + it * 44
                    val y = (if (compact) 54f else 88f + it % 2 * 23) + if (living) 9 * sin(t * 1.6f + it * 2) - 2 * flap else 0f
                    at(x, y) {
                        shape(0xff241934.toInt()) {
                            moveTo(-18f, -8 * flap); quadTo(-5f, -7f, 0f, 0f); quadTo(5f, -8f, 18f, -9 * flap)
                            lineTo(12f, 3 * flap + 1); lineTo(6f, 2f); lineTo(0f, 8f); lineTo(-6f, 2f); lineTo(-12f, 3 * flap + 1)
                        }
                    }
                }
            }
            else -> Unit
        }
    }

    private fun Canvas.bunny(t: Float) {
        val p = wrap(t - 3, 11f) / 4
        if (p >= 1) return
        val up = (1.3f * sin(p * HALF_TURN)).coerceAtMost(1f)
        val twitch = .12f * sin(t * 7) * sin(t * 1.7f).coerceAtLeast(0f)
        val fur = 0xfffffaf5.toInt()
        save()
        clipRect(0f, 0f, 380f, base + 15)
        at(26f, base + 40 - up * 45) {
            for (side in intArrayOf(-1, 1)) at(side * 5f, -8f, side * .16f + twitch) {
                oval(0f, -11f, 4.5f, 13f, fur)
                oval(0f, -11f, 2f, 9f, 0xffffb3c4.toInt())
            }
            disc(0f, 0f, 12f, fur)
            disc(-4.5f, -1f, 1.7f, ink)
            disc(4.5f, -1f, 1.7f, ink)
            oval(0f, 3f, 1.8f, 1.3f, 0xffff7f9c.toInt())
        }
        restore()
    }

    private fun Canvas.garland(t: Float) = at(0f, if (compact) 4f else 50f) {
        line(0xff173553.toInt(), 1.6f) { moveTo(0f, 0f); quadTo(190f, 48f, 380f, 0f) }
        repeat(16) {
            val u = (it + .5f) / 16
            val x = u * 380
            val y = 96 * u * (1 - u)
            val color = lights[it % lights.size]
            if (event == Celebration.CHRISTMAS) {
                val glow = bulb(t, it)
                halo(x, y + 5, 17f, color, .75f * glow)
                disc(x, y + 5, 5f, mix(mix(color, 0xff173553.toInt(), .55f), color, glow))
                disc(x - 1.5f, y + 3.5f, 1.5f, tint(-1, .8f * glow))
            } else {
                val swing = if (living) .22f * sin(t * 3 - it * .8f) + .5f * wind(t, x) else 0f
                shape(color) { moveTo(x - 9, y); lineTo(x + 9, y); lineTo(x + 15 * sin(swing), y + 15 * cos(swing)) }
            }
        }
    }

    private fun Canvas.rocket(t: Float, burst: Burst) {
        val color = burst.color
        val open = burst.open
        if (open < 0) {
            val p = burst.progress / .28f
            val y = horizon + (burst.y - horizon) * (1 - (1 - p).pow(2))
            line(0xccffe296.toInt(), 2.2f) {
                moveTo(burst.x + 2 * sin(t * 20), (y + 18 * (1 - p) + 4).coerceAtMost(horizon)); lineTo(burst.x, y)
            }
            disc(burst.x, y, 2f, -1)
            return
        }
        val spread = burst.size * (1 - (1 - open).pow(3))
        val fall = burst.fall
        halo(burst.x, burst.flashY, burst.size * 1.3f, color, .5f * (1 - open / .3f))
        repeat(20) {
            val angle = it * TAU / 20 + burst.seed
            val r = if (it % 2 == 1) spread else spread * .66f
            line(tint(if (it % 2 == 1) color else -1, 1 - open * open), 2.2f) {
                moveTo(burst.x + cos(angle) * r * .72f, burst.y + sin(angle) * r * .72f + fall * .7f)
                lineTo(burst.x + cos(angle) * r, burst.y + sin(angle) * r + fall)
            }
        }
    }

    private fun Canvas.particles(t: Float) {
        repeat(if (compact) 7 else 22) {
            if (event == Celebration.VALENTINE) {
                val p = wrap(t / (11 + it % 5 * 2) + it * .37f, 1f)
                val beat = if (living) 1 + .16f * sin(t * 5 + it).coerceAtLeast(0f).pow(4) else 1f
                at(
                    it * 101 % 380 + 13 * sin(t * .9f + it), artHeight + 14 - p * (artHeight + 28),
                    .22f * sin(t * 1.2f + it), (.65f + it % 4 * .2f) * beat,
                ) {
                    shape(tint(0xffff6284.toInt(), 4 * (1 - p))) {
                        moveTo(0f, 7f); cubicTo(-18f, -5f, -6f, -11f, 0f, -5f); cubicTo(6f, -11f, 18f, -5f, 0f, 7f)
                    }
                }
                return@repeat
            }
            val snow = scene.season == Season.WINTER && !party
            val carried = gustTravel(t - it * .02f) * ((if (snow) 90 else 150) + it % 3 * 35)
            val x = wrap(it * 101 + carried + 12 * sin(t * .8f + it), 420f) - 20
            val y = wrap(t / 16 * (1 + it % 2) + it * .37f, 1f) * (artHeight + 24) - 12
            // Une feuille ou un confetti se retourne en tombant.
            val flip = if (snow) 1f else .35f + .65f * abs(cos(t * (1.6f + it % 3 * .5f) + it))
            at(x, y, t * TAU / 16 + it, flip, 1f) {
                when {
                    party -> {
                        paint.color = lights[it % lights.size]
                        drawRect(-2f, -4f, 2f, 4f, paint)
                    }
                    snow -> disc(0f, 0f, 1.5f + it % 3, -1)
                    else -> oval(0f, 0f, 3f, 7f, if (scene.season == Season.SPRING) 0xffff99bc.toInt() else 0xffee7331.toInt())
                }
            }
        }
    }
}
