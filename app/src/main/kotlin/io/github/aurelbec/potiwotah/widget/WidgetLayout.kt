package io.github.aurelbec.potiwotah.widget

import io.github.aurelbec.potiwotah.domain.Vessel

internal enum class WidgetMode { ROW, COLUMN, STANDARD, SUMMARY }

internal data class WidgetRect(val x: Float, val y: Float, val width: Float, val height: Float)

/** Dimensions en dp fournies par le lanceur. Glance et le dessin partagent les mêmes zones. */
internal class WidgetLayout(val width: Float, val height: Float, enabled: Set<Vessel> = Vessel.entries.toSet()) {
    val vessels = Vessel.entries.filter { it in enabled }
    val mode = when {
        vessels.isEmpty() || (width < 104f && height < 104f) -> WidgetMode.SUMMARY
        height < 104f -> WidgetMode.ROW
        width < 104f -> WidgetMode.COLUMN
        else -> WidgetMode.STANDARD
    }

    private val vertical = mode == WidgetMode.COLUMN
    private val length = if (vertical) height else width
    private val breadth = if (vertical) width else height
    private val count = vessels.size
    private val actionLength = when (mode) {
        WidgetMode.STANDARD -> width
        WidgetMode.SUMMARY -> 0f
        else -> if (count == 1) minOf(length * .72f, breadth.coerceIn(48f, 76f))
        else minOf(length * .72f, length * .4f + 52f, minOf(182f, 62f * count + 4f))
    }
    private val actionDepth = if (mode == WidgetMode.STANDARD) {
        (height * .38f).coerceIn(48f, 68f).coerceAtMost(height / 2)
    } else breadth

    val infoWidth = if (mode == WidgetMode.ROW) width - actionLength else width
    val infoHeight = when (mode) {
        WidgetMode.STANDARD -> height - actionDepth
        WidgetMode.COLUMN -> height - actionLength
        else -> height
    }
    val stackInfo = vertical || infoWidth < 90f || (mode == WidgetMode.SUMMARY && height > width)
    val showVolume = (mode == WidgetMode.ROW || mode == WidgetMode.SUMMARY) && !stackInfo && infoWidth >= 128f && height >= 50f

    val outlineInset = 1f
    val outlineStroke = 3.6f
    val buttonStroke = 1.7f
    val radius = minOf(24f, minOf(width, height) * .28f)
    val gap = if (mode == WidgetMode.STANDARD) {
        minOf((width * .04f).coerceIn(5f, 12f), actionDepth * .15f)
    } else {
        minOf((length * .026f).coerceIn(3f, 7f), breadth * .1f)
    }

    // Le canevas centre chaque trait sur son tracé. Le vide visible doit rester égal.
    private val inset = outlineInset + outlineStroke / 2 + gap + buttonStroke / 2
    private val spacing = gap + buttonStroke

    fun buttonRadius(rect: WidgetRect) =
        minOf(minOf(rect.width, rect.height) * .32f, radius + outlineInset - inset)

    // Les cibles occupent toute la bande, y compris les espaces entre les dessins.
    val buttons = if (mode == WidgetMode.SUMMARY) emptyList() else List(count) { index ->
        val size = (actionLength - 2 * inset - (count - 1) * spacing) / count
        val start = length - actionLength + inset + index * (size + spacing)
        if (mode == WidgetMode.STANDARD) {
            val depth = minOf(size, actionDepth - inset - gap / 2)
            WidgetRect(start, height - inset - depth, size, depth)
        } else {
            val depth = minOf(size, breadth - 2 * inset)
            val offset = (breadth - depth) / 2
            if (vertical) WidgetRect(offset, start, depth, size) else WidgetRect(start, offset, size, depth)
        }
    }
}
