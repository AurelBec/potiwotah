package io.github.aurelbec.potiwotah.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetArtTest {
    @Test
    fun `les espaces sont reguliers et chaque bouton reste dans sa zone tactile`() {
        for (width in listOf(96f, 110f, 180f, 203f, 360f, 600f)) {
            for (height in listOf(60f, 110f, 160f, 321f, 600f)) {
                val buttons = WidgetButtons(width, height)
                var previousRight = 0f
                repeat(3) { index ->
                    val left = buttons.left(index)
                    assertEquals(buttons.gap, left - previousRight, .001f)
                    previousRight = left + buttons.buttonWidth
                    assertTrue(left >= index * width / 3)
                    assertTrue(previousRight <= (index + 1) * width / 3)
                }
                assertEquals(buttons.gap, width - previousRight, .001f)
                assertEquals(buttons.gap, height - buttons.top - buttons.buttonHeight, .001f)
                assertTrue(buttons.top >= height - actionHeight(height))
            }
        }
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
    fun `les boutons gardent leur zone tactile et laissent de la place au chat`() {
        for (height in 110..600) {
            val buttons = actionHeight(height.toFloat())
            assertTrue(buttons in 48f..68f)
            assertTrue(height - buttons >= buttons)
        }
    }

    @Test
    fun `un ancien widget reduit a une ligne conserve les deux zones`() {
        assertEquals(30f, actionHeight(60f), 0.01f)
    }
}
