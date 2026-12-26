package io.github.aurelbec.potiwotah.preferences

import androidx.datastore.preferences.core.mutablePreferencesOf
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.Moment
import io.github.aurelbec.potiwotah.domain.PhraseBook
import io.github.aurelbec.potiwotah.domain.PhraseTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhraseStorageTest {
    private val pirate = MascotStage.PIRATE
    private val initial = PhraseBook()

    @Test
    fun `le nom reste dynamique apres sauvegarde et revient a Potichat si vide`() {
        val prefs = mutablePreferencesOf()
        prefs.writePhrases(initial.save(null, Moment.REMINDER, null, "{nom} a soif !"))
        val template = prefs.readPhrases().custom.single().text
        assertEquals("{nom} a soif !", template)
        val cat = Appearance(catName = "  Oscar ")
        assertEquals("Oscar a soif !", cat.personalize(template))
        assertEquals("d’Oscar", cat.ofCat)
        assertEquals("de Moka", cat.copy(catName = "Moka").ofCat)
        assertEquals("Potichat a soif !", cat.copy(catName = " ").personalize(template))
        assertEquals("Oscar et Oscar", cat.personalize("{nom} et {nom}"))
    }

    @Test
    fun `les salutations alternent sans reutiliser les phrases decochees`() {
        val empty = initial.all.fold(initial) { book, phrase -> book.toggle(phrase.id) }
        assertEquals(null, empty.nextHome(pirate, null))
        val one = empty.save(null, Moment.HOME, null, "Coucou")
        assertEquals("Coucou", one.nextHome(pirate, "Coucou"))
        val two = one.save(null, Moment.HOME, pirate, "Ohé")
        assertEquals("Ohé", two.nextHome(pirate, "Coucou"))
        assertEquals("Coucou", two.nextHome(pirate, "Ohé"))
        assertEquals("Coucou", two.nextHome(MascotStage.FISH, "Coucou"))
        assertTrue(initial.all.all { it.text.length <= PhraseBook.MAX_LENGTH })
    }

    @Test
    fun `les phrases par defaut ont des identifiants uniques et le catalogue reste intact`() {
        assertEquals(initial.all.size, initial.all.map { it.id }.distinct().size)
        for (stage in MascotStage.entries) {
            assertTrue(initial.choices(Moment.INTAKE, stage).isNotEmpty())
            assertTrue(initial.choices(Moment.HOME, stage).isNotEmpty())
            assertTrue(initial.choices(Moment.REMINDER, stage).isNotEmpty())
        }
        val phrase = initial.all.first()
        val off = initial.toggle(phrase.id)
        assertEquals(off, off.save(phrase.id, phrase.moment, phrase.stage, "autre").delete(phrase.id))
        assertEquals(initial, off.toggle(phrase.id))
    }

    @Test
    fun `seuls les textes actifs du bon moment et du bon chat sont proposes`() {
        val empty = initial.all.fold(initial) { book, phrase -> book.toggle(phrase.id) }
        assertTrue(empty.choices(Moment.REMINDER, pirate).isEmpty())
        val book = empty.save(null, Moment.INTAKE, null, "Bravo !")
            .save(null, Moment.INTAKE, pirate, "Cap sur le verre !")
            .save(null, Moment.HOME, pirate, "Bonjour !")
        assertEquals(listOf("Bravo !"), book.choices(Moment.INTAKE, MascotStage.FISH))
        assertEquals(listOf("Bravo !", "Cap sur le verre !"), book.choices(Moment.INTAKE, pirate))
        assertEquals(listOf("Bonjour !"), book.choices(Moment.HOME, pirate))
    }

    @Test
    fun `les modifications et desactivations survivent a la relecture`() {
        val prefs = mutablePreferencesOf()
        val book = initial.save(null, Moment.REMINDER, pirate, "Coucou").save(null, Moment.HOME, null, "Yo")
        val id = book.custom.first().id
        val updated = book.toggle(id).toggle("common1").save(id, Moment.REMINDER, pirate, " Eau | 💧 ")
        prefs.writePhrases(updated)
        val restored = prefs.readPhrases()
        assertEquals(updated.disabled, restored.disabled)
        assertEquals(updated.custom.toSet(), restored.custom.toSet())
        assertTrue("Eau | 💧" in restored.toggle(id).choices(Moment.REMINDER, pirate))
        val removed = restored.delete(id)
        assertEquals(setOf("common1"), removed.disabled)
        assertEquals("Yo", removed.custom.single().text)
        assertEquals(removed, removed.save(null, Moment.HOME, null, "   "))
    }

    @Test fun themeStorage() {
        val prefs = mutablePreferencesOf()
        val key = androidx.datastore.preferences.core.stringSetPreferencesKey("personal_phrases")
        prefs[key] = setOf("old|HOME||A | B")
        val old = prefs.readPhrases()
        assertEquals(PhraseTheme.GENERAL, old.custom.single().theme)
        assertEquals("A | B", old.custom.single().text)
        val themed = old.save("old", Moment.HOME, null, "{nom} | Noël", PhraseTheme.CHRISTMAS).toggle("old")
        prefs.writePhrases(themed)
        assertEquals(themed, prefs.readPhrases())
        prefs.writePhrases(themed.delete("old"))
        assertEquals(initial, prefs.readPhrases())
    }
}
