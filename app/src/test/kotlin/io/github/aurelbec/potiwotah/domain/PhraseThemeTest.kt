package io.github.aurelbec.potiwotah.domain

import java.time.LocalDateTime
import java.time.MonthDay
import org.junit.Assert.*
import org.junit.Test

class PhraseThemeTest {
    private val book = PhraseBook()
    private val christmas = LocalDateTime.of(2026, 12, 25, 12, 0)
    private val fish = MascotStage.FISH

    @Test fun birthdayAndSwitches() {
        val settings = AmbienceSettings(scenery = false, cats = false, birthday = MonthDay.of(12, 25))
        val themes = settings.resolve(christmas).phraseThemes
        assertEquals(setOf(PhraseTheme.BIRTHDAY, PhraseTheme.WINTER, PhraseTheme.NOON), themes)
        assertTrue(settings.copy(phrases = false).resolve(christmas).phraseThemes.isEmpty())
        assertEquals(themes - PhraseTheme.BIRTHDAY, settings.copy(celebrations = false).resolve(christmas).phraseThemes)
        val birthday = book.all.filter { it.theme == PhraseTheme.BIRTHDAY && it.stage == null }.map { it.text }
        val greeting = book.nextHome(fish, null, themes)
        assertTrue(greeting in birthday)
        assertNotEquals(greeting, book.nextHome(fish, greeting, themes))
    }

    @Test fun summerFish() {
        val line = "Si t’as trop chaud, viens dans mon bocal."
        val themes = Ambience(Season.SUMMER, 900, null).phraseThemes()
        assertTrue(line in book.choices(Moment.HOME, fish, themes))
        assertFalse(line in book.choices(Moment.HOME, MascotStage.CACTUS, themes))
        assertFalse(line in book.choices(Moment.HOME, fish))
        assertFalse(line in book.toggle("fish-heat").choices(Moment.HOME, fish, themes))
    }

    @Test fun dayParts() {
        for (season in Season.entries) {
            for ((minute, expected) in listOf(
                season.sunrise to PhraseTheme.DAWN, 600 to PhraseTheme.MORNING, 720 to PhraseTheme.NOON,
                840 to PhraseTheme.AFTERNOON, season.sunset - 20 to PhraseTheme.DUSK, season.sunset to PhraseTheme.NIGHT,
            )) {
                val themes = Ambience(season, minute, null).phraseThemes()
                assertEquals(2, themes.size)
                assertTrue(expected in themes)
            }
        }
    }

    @Test fun selectedLines() {
        val additions = book.all.filter { it.id.startsWith("series2-") }
        assertEquals(41, additions.size)
        assertEquals(41, additions.map { it.text }.distinct().size)
        assertTrue(additions.all { it.text.length <= PhraseBook.MAX_LENGTH })
        assertEquals(MascotStage.CHAMPION, additions.single { it.id == "series2-c15" }.stage)
        assertEquals(MascotStage.MERMAID, additions.single { it.id == "series2-c16" }.stage)
        assertEquals(PhraseTheme.NOON, additions.single { it.id == "series2-m4" }.theme)
        assertEquals(PhraseTheme.AFTERNOON, additions.single { it.id == "series2-m5" }.theme)
    }
}
