package io.github.aurelbec.potiwotah.domain

import java.time.LocalDateTime
import java.time.MonthDay
import org.junit.Assert.*
import org.junit.Test

class AmbienceTest {
    private val now = LocalDateTime.of(2026, 12, 25, 18, 30)
    private fun at(day: String, time: String = "12:00") =
        AmbienceSettings().resolve(LocalDateTime.parse("${day}T$time")).scenery!!

    @Test fun independentDestinations() {
        for (scenery in listOf(false, true)) for (cats in listOf(false, true)) {
            val result = AmbienceSettings(scenery, cats).resolve(now)
            assertEquals(scenery, result.scenery != null)
            assertEquals(cats, result.cats != null)
            if (cats) assertEquals(Celebration.CHRISTMAS, result.cats?.celebration)
        }
    }

    @Test fun birthdayOverridesHolidayEveryYear() {
        val settings = AmbienceSettings(birthday = MonthDay.of(12, 25))
        assertEquals(Celebration.BIRTHDAY, settings.resolve(now.plusYears(1)).scenery?.celebration)
        assertEquals(Celebration.BIRTHDAY, settings.resolve(now).cats?.celebration)
        val plain = settings.copy(celebrations = false).resolve(now)
        assertNull(plain.scenery?.celebration)
        assertNull(plain.cats?.celebration)
        assertEquals(Season.WINTER, plain.scenery?.season)
    }

    @Test fun events() {
        assertEquals(Celebration.CHRISTMAS, at("2026-12-24").celebration)
        assertEquals(Celebration.CHRISTMAS, at("2026-12-26").celebration)
        assertNull(at("2026-12-27").celebration)
        assertEquals(Celebration.NEW_YEAR, at("2026-12-31").celebration)
        assertEquals(Celebration.NEW_YEAR, at("2027-01-01").celebration)
        assertEquals(Celebration.VALENTINE, at("2027-02-14").celebration)
        assertEquals(Celebration.EASTER, at("2026-04-05").celebration)
        assertEquals(Celebration.EASTER, at("2027-03-28").celebration)
        assertNull(at("2027-04-05").celebration)
        assertEquals(Celebration.BASTILLE_DAY, at("2027-07-14").celebration)
        assertEquals(Celebration.HALLOWEEN, at("2027-10-31").celebration)
    }

    @Test fun seasonsAndSunlight() {
        assertEquals(Season.SPRING, at("2026-03-01").season)
        assertEquals(Season.SUMMER, at("2026-08-31").season)
        assertEquals(Season.AUTUMN, at("2026-09-01").season)
        assertTrue(at("2026-12-01", "07:59").night)
        assertFalse(at("2026-12-01", "08:00").night)
        assertTrue(at("2026-12-01", "17:00").night)
        assertFalse(at("2026-07-01", "21:29").night)
        assertTrue(at("2026-07-01", "21:30").night)
    }
}
