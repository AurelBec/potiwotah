package io.github.aurelbec.potiwotah.widget

import android.content.Context
import androidx.core.graphics.ColorUtils
import io.github.aurelbec.potiwotah.PhoneClock
import io.github.aurelbec.potiwotah.domain.Ambience
import io.github.aurelbec.potiwotah.domain.Celebration
import io.github.aurelbec.potiwotah.domain.Season
import io.github.aurelbec.potiwotah.ui.landscape
import java.time.LocalDateTime
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import io.github.aurelbec.potiwotah.ui.picture
import kotlin.math.sqrt

private const val INK = 0xff172e50.toInt()

// Allow some oversampling on launchers that enlarge the widget. Leave room in
// RemoteViews for the other orientation, and cap allocations on tablets.
internal fun renderScale(width: Float, height: Float, density: Float, screenPixels: Int): Float {
    val pixelBudget = minOf(1_000_000f, screenPixels * .4f)
    return minOf(density * 1.5f, sqrt(pixelBudget / (width * height)))
}

internal fun widgetArt(context: Context, day: DayProgress, appearance: Appearance, layout: WidgetLayout,
    scene: Ambience? = appearance.ambience.resolve(LocalDateTime.now(PhoneClock)).scenery,
): Bitmap {
    val width = layout.width
    val height = layout.height
    val metrics = context.resources.displayMetrics
    val scale = renderScale(width, height, metrics.density, metrics.widthPixels * metrics.heightPixels)
    val result = createBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
    val canvas = Canvas(result)
    canvas.scale(result.width / width, result.height / height)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val header = layout.infoHeight
    val infoWidth = layout.infoWidth
    val radius = layout.radius
    val inset = layout.outlineInset
    val bounds = RectF(inset, inset, width - inset, height - inset)
    val outline = Path().apply { addRoundRect(bounds, radius, radius, Path.Direction.CW) }
    canvas.clipPath(outline)
    val colors = scene?.landscape()
    val night = scene?.night == true
    val sky = when {
        colors == null -> 0xffe6faff.toInt()
        night -> ColorUtils.blendARGB(colors.sky, INK, .45f)
        else -> ColorUtils.blendARGB(colors.horizon, -1, .42f)
    }
    canvas.drawColor(sky)
    val water = height * (1 - day.fraction.coerceIn(0f, 1f))
    val amplitude = minOf(height * .04f, water, height - water)
    paint.color = if (night) 0xff165078.toInt() else 0xff63d7fa.toInt()
    canvas.drawPath(Path().apply {
        moveTo(0f, water)
        quadTo(width / 4, water - amplitude, width / 2, water)
        quadTo(width * .75f, water + amplitude, width, water)
        lineTo(width, height)
        lineTo(0f, height)
        close()
    }, paint)
    if (scene != null) {
        val accent = when (scene.celebration) {
            Celebration.VALENTINE -> 0xffff6284.toInt()
            Celebration.HALLOWEEN -> 0xffff873c.toInt()
            Celebration.NEW_YEAR, Celebration.BIRTHDAY -> 0xffffd253.toInt()
            else -> when (scene.season) {
                Season.WINTER -> -1
                Season.SPRING -> 0xffff85aa.toInt()
                Season.SUMMER -> 0xffffcd4a.toInt()
                Season.AUTUMN -> 0xfff28041.toInt()
            }
        }
        paint.color = accent
        canvas.drawCircle(7f, header*.45f, 2f, paint)
        canvas.drawCircle(10f, header*.65f, 1.4f, paint)
        val garland = when (scene.celebration) {
            Celebration.BASTILLE_DAY -> listOf(0xff558bff.toInt(), -1, 0xffff5757.toInt())
            Celebration.CHRISTMAS, Celebration.BIRTHDAY, Celebration.NEW_YEAR ->
                listOf(0xffff686e.toInt(), 0xffffc343.toInt(), 0xff50daba.toInt())
            else -> emptyList()
        }
        if (garland.isNotEmpty()) {
            val count = (infoWidth/12).toInt().coerceIn(3,18)
            repeat(count) {
                val t = (it + .5f) / count
                paint.color = garland[it % garland.size]
                canvas.drawCircle(infoWidth*t, 4f + 16*t*(1-t), 1.8f, paint)
            }
        }
    }
    paint.color = 0xaaffffff.toInt()
    canvas.drawCircle(infoWidth * .09f, header * .32f, 3f, paint)
    canvas.drawCircle(infoWidth * .13f, header * .22f, 1.7f, paint)
    paint.color = if (night) -1 else INK
    if (layout.mode == WidgetMode.STANDARD) for (i in 1..4) {
        val y = header * (.14f + i * .16f)
        canvas.drawRoundRect(width - if (i % 2 == 0) 10f else 6f, y, width, y + 1.6f, 1f, 1f, paint)
    }

    fun picture(resource: Int, x: Float, y: Float, side: Float) {
        val image = BitmapFactory.decodeResource(context.resources, resource)
        val factor = side / maxOf(image.width, image.height) / 2
        val w = image.width * factor
        val h = image.height * factor
        canvas.drawBitmap(image, null, RectF(x - w, y - h, x + w, y + h), paint)
    }

    paint.typeface = context.resources.getFont(R.font.fredoka)
    paint.setFontVariationSettings("'wght' 600")
    paint.textAlign = Paint.Align.CENTER

    fun textSize(text: String, preferred: Float, available: Float): Float {
        paint.textSize = preferred
        return preferred * minOf(1f, available / paint.measureText(text))
    }

    fun label(text: String, x: Float, y: Float, size: Float) {
        paint.textSize = size
        canvas.drawText(text, x, y - (paint.ascent() + paint.descent()) / 2, paint)
    }

    val percent = "${day.percent}%"
    val showCat = appearance.widgetShowsCat
    val cat = day.stage.picture(appearance)
    if (layout.stackInfo) {
        val size = textSize(percent, minOf(header * if (showCat) .26f else .5f, 27f), infoWidth - 8f)
        val catHeight = if (showCat) minOf(header - size * 1.25f - 6f, infoWidth - 4f) else 0f
        val top = (header - catHeight - size) / 2
        if (showCat) picture(cat, infoWidth / 2, top + catHeight / 2, catHeight)
        label(percent, infoWidth / 2, top + catHeight + size / 2, size)
    } else {
        val compact = layout.mode == WidgetMode.ROW || header < 104f
        val catSize = if (showCat) minOf(header * .87f, infoWidth * .41f) else 0f
        val available = infoWidth - catSize - if (compact) 10f else 24f
        val size = textSize(percent, minOf(header * .46f, if (compact) 26f else 44f), available)
        val percentWidth = paint.measureText(percent) * size / paint.textSize
        val volume = "${formatNumber(day.totalMl)} / ${formatMl(day.goalMl)}"
        val volumeSize = if (layout.showVolume) textSize(volume, 11f, available) else 0f
        val withVolume = volumeSize >= 9f
        val textWidth = if (withVolume) maxOf(percentWidth, paint.measureText(volume) * volumeSize / paint.textSize) else percentWidth
        val left = (infoWidth - catSize - textWidth) / 2
        val center = left + catSize + textWidth / 2
        if (showCat) picture(cat, left + catSize * .45f, header * .51f, catSize)
        label(percent, center, header / 2 - if (withVolume) 7f else 0f, size)
        if (withVolume) label(volume, center, header / 2 + size / 2 + 2f, volumeSize)
    }

    layout.buttons.forEachIndexed { index, button ->
        val vessel = layout.vessels[index]
        val edge = minOf(button.width, button.height)
        val corner = layout.buttonRadius(button)
        val rect = RectF(button.x, button.y, button.x + button.width, button.y + button.height)
        paint.style = Paint.Style.FILL
        paint.color = when (vessel) {
            Vessel.SMALL_GLASS -> 0xffaaeddc.toInt()
            Vessel.CUP -> 0xffffe38d.toInt()
            Vessel.FLASK -> 0xffffb29f.toInt()
        }
        canvas.drawRoundRect(rect, corner, corner, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = layout.buttonStroke
        paint.color = INK
        canvas.drawRoundRect(rect, corner, corner, paint)
        picture(vessel.picture, rect.centerX(), rect.centerY(), edge * .8f)
    }
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = layout.outlineStroke
    paint.color = INK
    canvas.drawPath(outline, paint)
    return result
}
