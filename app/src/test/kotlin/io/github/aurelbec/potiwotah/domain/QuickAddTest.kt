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
    fun `un troisieme contenant sur le widget remplace le plus ancien`() {
        val quickAdd = QuickAdd(onWidget = listOf(Vessel.CUP, Vessel.FLASK)).toggleWidget(Vessel.SMALL_GLASS)
        assertEquals(listOf(Vessel.FLASK, Vessel.SMALL_GLASS), quickAdd.onWidget)
        assertEquals(listOf(Vessel.SMALL_GLASS, Vessel.FLASK), quickAdd.widgetVessels) // ordre de l'accueil
    }

    @Test
    fun `le widget garde toujours au moins un contenant`() {
        val single = QuickAdd(onWidget = listOf(Vessel.CUP))
        assertEquals(single, single.toggleWidget(Vessel.CUP))
        assertEquals(listOf(Vessel.FLASK), QuickAdd().toggleWidget(Vessel.CUP).onWidget)
    }

    @Test
    fun `le nom du potichat ne reste jamais vide`() {
        assertEquals("Potichat", Appearance.displayName("   "))
        assertEquals("Minou", Appearance.displayName(" Minou "))
        assertEquals("Minou a soif", ReminderMessages.title("Minou"))
    }
}
