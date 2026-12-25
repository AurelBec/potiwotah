package io.github.aurelbec.potiwotah.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickAddTest {
    @Test
    fun `sans reglage, les quantites de la spec`() {
        val quickAdd = QuickAdd()
        assertEquals(listOf(100, 250, 500), Vessel.entries.map { quickAdd.amountOf(it) })
    }

    @Test
    fun `une quantite reste entre 50 ml et 1,5 L`() {
        assertEquals(50, QuickAdd().withAmount(Vessel.SMALL_GLASS, 0).amountOf(Vessel.SMALL_GLASS))
        assertEquals(1500, QuickAdd().withAmount(Vessel.FLASK, 2000).amountOf(Vessel.FLASK))
    }

    @Test
    fun `les trois quantites sont independantes meme si deux valeurs coincident`() {
        val quickAdd = QuickAdd().withAmount(Vessel.CUP, 500).withAmount(Vessel.FLASK, 900)
        assertEquals(listOf(100, 500, 900), Vessel.entries.map(quickAdd::amountOf))
    }

    @Test
    fun `le nom du potichat ne reste jamais vide`() {
        assertEquals("Potichat", Appearance.displayName("   "))
        assertEquals("Minou", Appearance.displayName(" Minou "))
        assertEquals("Minou a soif", ReminderMessages.title("Minou"))
        val nineteen = "a".repeat(19)
        assertEquals(nineteen, Appearance.displayName("$nineteen🐱"))
        assertEquals("a".repeat(18) + "🐱", Appearance.displayName("a".repeat(18) + "🐱!"))
    }
}
