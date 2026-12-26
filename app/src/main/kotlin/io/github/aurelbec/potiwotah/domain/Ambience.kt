package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.MonthDay

enum class Season(val sunrise: Int, val sunset: Int) {
    WINTER(480, 1020), SPRING(408, 1200), SUMMER(360, 1290), AUTUMN(456, 1110)
}

enum class Celebration { CHRISTMAS, NEW_YEAR, VALENTINE, EASTER, BASTILLE_DAY, HALLOWEEN, BIRTHDAY }

data class Ambience(val season: Season, val minute: Int, val celebration: Celebration?) {
    val night get() = minute !in season.sunrise until season.sunset
}

/** Les deux destinataires partagent le calendrier, mais chacun peut garder son aspect classique. */
data class AmbienceSettings(
    val scenery: Boolean = true,
    val cats: Boolean = true,
    val celebrations: Boolean = true,
    val birthday: MonthDay? = null,
    val phrases: Boolean = true,
    val simulation: SceneSimulation = SceneSimulation.Automatic,
    val living: Boolean = true,
) {
    fun resolve(now: LocalDateTime): Ambiences {
        val current = Ambience(
            Season.entries[(now.monthValue % 12) / 3],
            now.hour * 60 + now.minute,
            if (celebrations) celebration(now.toLocalDate()) else null,
        )
        val scene = simulation.applyTo(current)
        return Ambiences(
            scene.takeIf { scenery }, scene.takeIf { cats },
            if (phrases) scene.phraseThemes() else emptySet(),
        )
    }

    private fun celebration(date: LocalDate): Celebration? {
        if (birthday == MonthDay.from(date)) return Celebration.BIRTHDAY
        return when (date.monthValue * 100 + date.dayOfMonth) {
            in 1224..1226 -> Celebration.CHRISTMAS
            1231, 101 -> Celebration.NEW_YEAR
            214 -> Celebration.VALENTINE
            714 -> Celebration.BASTILLE_DAY
            1031 -> Celebration.HALLOWEEN
            else -> if (date == easter(date.year)) Celebration.EASTER else null
        }
    }
}

data class Ambiences(
    val scenery: Ambience?,
    val cats: Ambience?,
    val phraseThemes: Set<PhraseTheme> = emptySet(),
)

// Calcul grégorien de Meeus, Jones et Butcher.
private fun easter(year: Int): LocalDate {
    val a = year % 19
    val b = year / 100
    val c = year % 100
    val f = (b + 8) / 25
    val g = (b - f + 1) / 3
    val h = (19 * a + b - b / 4 - g + 15) % 30
    val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val base = h + l - 7 * m + 114
    return LocalDate.of(year, base / 31, base % 31 + 1)
}
