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
        else -> minOf(length * .72f, length * .4f + 52f, minOf(182f, 62f * count + 4f))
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

    val gap = if (mode == WidgetMode.STANDARD) {
        minOf((width * .05f).coerceIn(6f, 14f), actionDepth * .19f)
    } else {
        minOf((length * .026f).coerceIn(3f, 7f), breadth * .1f)
    }

    // Les cibles occupent toute la bande, y compris les espaces entre les dessins.
    val buttons = if (mode == WidgetMode.SUMMARY) emptyList() else List(count) { index ->
        val size = (actionLength - (count + 1) * gap) / count
        val start = length - actionLength + gap + index * (size + gap)
        if (mode == WidgetMode.STANDARD) {
            val depth = minOf(size, actionDepth - 1.5f * gap)
            WidgetRect(start, height - gap - depth, size, depth)
        } else {
            val depth = minOf(size, breadth - 2 * gap)
            val offset = (breadth - depth) / 2
            if (vertical) WidgetRect(offset, start, depth, size) else WidgetRect(start, offset, size, depth)
        }
    }
}
