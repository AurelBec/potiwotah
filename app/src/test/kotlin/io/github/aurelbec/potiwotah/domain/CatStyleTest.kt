package io.github.aurelbec.potiwotah.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class CatStyleTest {
    @Test
    fun `les quatre portraits se memorisent en un seul choix`() {
        assertEquals(listOf("Photo", "Roux", "Gris", "Tux"), CatStyle.entries.map { it.label })
        CatStyle.entries.forEach { style ->
            assertEquals(style, CatStyle.fromStored(style.name, null))
        }
    }

    @Test
    fun `la mise a jour conserve la photo ou le pelage actif`() {
        assertEquals(CatStyle.PHOTO, CatStyle.fromStored("PHOTO", "TUXEDO"))
        assertEquals(CatStyle.GINGER, CatStyle.fromStored("CARTOON", "GINGER"))
        assertEquals(CatStyle.GRAY_TABBY, CatStyle.fromStored("CARTOON", "GRAY_TABBY"))
        assertEquals(CatStyle.TUXEDO, CatStyle.fromStored("CARTOON", "TUXEDO"))
    }

    @Test
    fun `la photo est le choix initial et le style cartoon historique reste roux`() {
        assertEquals(CatStyle.PHOTO, Appearance().catStyle)
        assertEquals(CatStyle.PHOTO, CatStyle.fromStored(null, null))
        assertEquals(CatStyle.GINGER, CatStyle.fromStored("CARTOON", null))
        assertEquals(CatStyle.PHOTO, CatStyle.fromStored("INCONNU", "TUXEDO"))
    }
}
