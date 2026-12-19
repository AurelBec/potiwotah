package io.github.aurelbec.potiwotah.widget

import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.Vessel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetButtonsTest {
    @Test
    fun `chaque combinaison conserve l'ordre des boutons et libere les zones retirees`() {
        assertEquals(Vessel.entries.toSet(), Appearance().widgetButtons)
        for (mask in 0..7) {
            val buttons = Vessel.entries.filter { mask and (1 shl it.ordinal) != 0 }
            for ((w, h) in listOf(68 to 166, 166 to 68, 166 to 166, 342 to 68)) {
                val layout = WidgetLayout(w.toFloat(), h.toFloat(), buttons.reversed().toSet())
                assertEquals(buttons, layout.vessels)
                assertEquals(buttons.size, layout.buttons.size)
                if (buttons.isEmpty()) {
                    assertEquals(WidgetMode.SUMMARY, layout.mode)
                    assertEquals(layout.width, layout.infoWidth)
                    assertEquals(layout.height, layout.infoHeight)
                }
                layout.buttons.forEachIndexed { index, rect ->
                    val vertical = layout.mode == WidgetMode.COLUMN
                    val offset = when (layout.mode) {
                        WidgetMode.COLUMN -> layout.infoHeight
                        WidgetMode.ROW -> layout.infoWidth
                        else -> 0f
                    }
                    val length = ((if (vertical) layout.height else layout.width) - offset) / buttons.size
                    val start = if (vertical) rect.y else rect.x
                    assertTrue(start >= offset + index * length)
                    assertTrue(start + (if (vertical) rect.height else rect.width) <= offset + (index + 1) * length)
                }
            }
        }
    }
}
