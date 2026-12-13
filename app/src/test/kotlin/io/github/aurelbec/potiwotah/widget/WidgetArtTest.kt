package io.github.aurelbec.potiwotah.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetArtTest {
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
