package io.github.aurelbec.potiwotah.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.ui.picture

private const val INK = 0xff172e50.toInt()

// Same geometry for the launcher's touch targets and the preview in Settings.
fun actionHeight(height: Float) = (height * .38f).coerceIn(48f, 68f).coerceAtMost(height / 2)

/** Draw at most 384 px per side to keep RemoteViews small, even on tablets. */
fun widgetArt(context: Context, day: DayProgress, appearance: Appearance, width: Float, height: Float): Bitmap {
    val scale = 384f / maxOf(width, height)
    val result = createBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1))
    val canvas = Canvas(result)
    canvas.scale(scale, scale)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val header = height - actionHeight(height)
    val radius = minOf(24f, width / 6, height / 5)
    val bounds = RectF(1f, 1f, width - 1, height - 1)
    val outline = Path().apply { addRoundRect(bounds, radius, radius, Path.Direction.CW) }
    canvas.clipPath(outline)
    canvas.drawColor(0xffe6faff.toInt())
    val water = height * (1 - day.fraction.coerceIn(0f, 1f))
    val amplitude = minOf(height * .04f, water, height - water)
    paint.color = 0xff63d7fa.toInt()
    canvas.drawPath(Path().apply {
        moveTo(0f, water)
        quadTo(width / 4, water - amplitude, width / 2, water)
        quadTo(width * .75f, water + amplitude, width, water)
        lineTo(width, height)
        lineTo(0f, height)
        close()
    }, paint)
    paint.color = 0xaaffffff.toInt()
    canvas.drawCircle(width * .09f, header * .32f, 3f, paint)
    canvas.drawCircle(width * .13f, header * .22f, 1.7f, paint)
    paint.color = INK
    for (i in 1..4) {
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

    val catSize = if (appearance.widgetShowsCat) minOf(header * .87f, width * .41f) else 0f
    val label = "${day.percent}%"
    paint.typeface = Typeface.create(context.resources.getFont(R.font.fredoka), Typeface.BOLD)
    paint.textSize = minOf(header * .46f, 44f)
    val available = width - catSize - 24f
    paint.textSize *= minOf(1f, available / paint.measureText(label))
    val left = (width - catSize - paint.measureText(label)) / 2
    if (catSize > 0) picture(day.stage.picture(appearance.catStyle), left + catSize * .45f, header * .52f, catSize)
    canvas.drawText(label, left + catSize, header * .52f - (paint.ascent() + paint.descent()) / 2, paint)

    val cell = width / Vessel.entries.size
    val edge = minOf(cell * .83f, actionHeight(height) - 9f)
    val centerY = header + actionHeight(height) / 2 - 2
    Vessel.entries.forEachIndexed { index, vessel ->
        val x = cell * (index + .5f)
        val halfWidth = minOf(edge * .68f, cell * .42f)
        val rect = RectF(x - halfWidth, centerY - edge / 2, x + halfWidth, centerY + edge / 2)
        paint.style = Paint.Style.FILL
        paint.color = when (vessel) {
            Vessel.SMALL_GLASS -> 0xffaaeddc.toInt()
            Vessel.CUP -> 0xffffe38d.toInt()
            Vessel.FLASK -> 0xffffb29f.toInt()
        }
        canvas.drawRoundRect(rect, edge * .3f, edge * .3f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.7f
        paint.color = INK
        canvas.drawRoundRect(rect, edge * .3f, edge * .3f, paint)
        picture(vessel.picture, x, centerY, edge * .8f)
    }
    paint.strokeWidth = 3.6f
    canvas.drawPath(outline, paint)
    return result
}
