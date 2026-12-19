package io.github.aurelbec.potiwotah.widget

import io.github.aurelbec.potiwotah.domain.Vessel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetArtTest {
    @Test
    fun `un verre seul garde des coins concentriques et une marge visible sur trois cotes`() {
        val glass = setOf(Vessel.SMALL_GLASS)
        val row = WidgetLayout(166f, 68f, glass)
        val column = WidgetLayout(68f, 166f, glass)
        val button = row.buttons.single()
        assertEquals(WidgetRect(button.y, button.x, button.height, button.width), column.buttons.single())
        val margin = row.width - button.x - button.width
        assertEquals(button.y, margin, .001f)
        assertEquals(row.height - button.y - button.height, margin, .001f)
        assertTrue(margin - row.outlineInset - (row.outlineStroke + row.buttonStroke) / 2 >= 4f)
        assertEquals(row.radius + row.outlineInset, margin + row.buttonRadius(button), .001f)
    }

    @Test
    fun `les deux formats minimaux ont des boutons symetriques et gardent le chat en premier`() {
        val row = WidgetLayout(166f, 68f)
        val column = WidgetLayout(68f, 166f)
        assertEquals(WidgetMode.ROW, row.mode)
        assertEquals(WidgetMode.COLUMN, column.mode)
        assertTrue(row.stackInfo && column.stackInfo)
        assertEquals(row.infoWidth, column.infoHeight, .001f)
        assertEquals(3, row.buttons.size)
        row.buttons.forEachIndexed { index, rect ->
            assertEquals(WidgetRect(rect.y, rect.x, rect.height, rect.width), column.buttons[index])
            assertTrue(rect.x > row.infoWidth)
        }
    }

    @Test
    fun `les trois icones restent dans leur zone tactile avec des espaces reguliers`() {
        val sizes = listOf(40f, 60f, 68f, 96f, 103f, 104f, 110f, 166f, 203f, 254f, 321f, 360f, 600f)
        for (width in sizes) for (height in sizes) {
            val layout = WidgetLayout(width, height)
            assertTrue(layout.infoWidth > 0 && layout.infoHeight > 0)
            if (layout.mode == WidgetMode.SUMMARY) {
                assertTrue(layout.buttons.isEmpty())
                assertEquals(width, layout.infoWidth, .001f)
                assertEquals(height, layout.infoHeight, .001f)
                continue
            }
            assertEquals(3, layout.buttons.size)
            val vertical = layout.mode == WidgetMode.COLUMN
            val start = when (layout.mode) {
                WidgetMode.ROW -> layout.infoWidth
                WidgetMode.COLUMN -> layout.infoHeight
                else -> 0f
            }
            val end = if (vertical) height else width
            val cell = (end - start) / 3
            val frame = layout.outlineInset + layout.outlineStroke / 2
            val stroke = layout.buttonStroke / 2
            var previous = start + frame
            layout.buttons.forEachIndexed { index, rect ->
                val first = if (vertical) rect.y else rect.x
                val last = first + if (vertical) rect.height else rect.width
                assertTrue(rect.width > 0 && rect.height > 0)
                assertTrue(rect.x >= 0 && rect.x + rect.width <= width)
                assertTrue(rect.y >= 0 && rect.y + rect.height <= height)
                assertTrue(first >= start + index * cell)
                assertTrue(last <= start + (index + 1) * cell)
                assertEquals(layout.gap, first - stroke - previous, .001f)
                previous = last + stroke
                if (layout.mode == WidgetMode.STANDARD) {
                    assertTrue(rect.y >= layout.infoHeight)
                    assertEquals(layout.gap, height - frame - rect.y - rect.height - stroke, .001f)
                }
            }
            assertEquals(layout.gap, end - frame - previous, .001f)
        }
    }

    @Test
    fun `le volume apparait uniquement sur la ligne large`() {
        assertFalse(WidgetLayout(166f, 68f).showVolume)
        val medium = WidgetLayout(254f, 68f)
        assertFalse(medium.stackInfo)
        assertFalse(medium.showVolume)
        assertTrue(WidgetLayout(342f, 68f).showVolume)
        assertFalse(WidgetLayout(342f, 40f).showVolume)
        assertFalse(WidgetLayout(68f, 342f).showVolume)
        assertFalse(WidgetLayout(342f, 166f).showVolume)
    }

    @Test
    fun `le rendu suit la densite et reste borne sur grand ecran`() {
        val pixels = 1080 * 2400
        assertTrue(renderScale(203f, 321f, 2.75f, pixels) >= 2.75f)
        assertTrue(renderScale(203f, 321f, 2.75f, pixels) > renderScale(203f, 321f, 1f, pixels))
        val scale = renderScale(900f, 600f, 3f, pixels)
        assertTrue((900 * scale).toInt() * (600 * scale).toInt() <= pixels * .4f)
    }

    @Test
    fun `sur deux rangees les boutons laissent de la place au chat`() {
        for (height in 110..600) {
            val layout = WidgetLayout(166f, height.toFloat())
            assertEquals(WidgetMode.STANDARD, layout.mode)
            val buttons = height - layout.infoHeight
            assertTrue(buttons in 48f..68f)
            assertTrue(layout.infoHeight >= buttons)
        }
    }

    @Test
    fun `sur une seule case le widget ouvre uniquement le suivi`() {
        val layout = WidgetLayout(68f, 68f)
        assertEquals(WidgetMode.SUMMARY, layout.mode)
        assertTrue(layout.buttons.isEmpty())
    }
}
