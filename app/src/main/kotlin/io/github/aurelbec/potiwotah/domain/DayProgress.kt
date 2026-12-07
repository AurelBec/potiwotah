package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate

/** Une journée : ce qui a été bu, comparé à l'objectif en vigueur ce jour-là. */
data class DayProgress(val day: LocalDate, val totalMl: Int, val goalMl: Int) {
    val fraction: Float get() = if (goalMl <= 0) 0f else totalMl.toFloat() / goalMl
    val percent: Int get() = if (goalMl <= 0) 0 else totalMl * 100 / goalMl
    val goalReached: Boolean get() = goalMl > 0 && totalMl >= goalMl
    val stage: MascotStage get() = MascotStage.of(totalMl, goalMl)
}

/** Le stade du potichat, déduit de la progression de la journée (spec § Onglet 1). */
enum class MascotStage(val emoji: String, val label: String) {
    CACTUS("🌵", "Chat-Cactus"),
    CAMEL("🐪", "Chat-Chameau"),
    PIRATE("🏴‍☠️", "Chat-Pirate"),
    FISH("🐟", "Chat-Poisson"),
    CHAMPION("🥇", "Chat Champion"),
    MERMAID("🧜‍♀️", "Chat-Sirène"),
    ;

    companion object {
        fun of(totalMl: Int, goalMl: Int): MascotStage {
            if (goalMl <= 0) return CACTUS
            if (totalMl > goalMl) return MERMAID
            val percent = totalMl * 100 / goalMl
            return when {
                percent < 20 -> CACTUS
                percent < 50 -> CAMEL
                percent < 70 -> PIRATE
                percent < 90 -> FISH
                else -> CHAMPION
            }
        }
    }
}

/** Les contenants de l'ajout rapide. */
enum class Vessel(val emoji: String, val label: String, val amountMl: Int) {
    SMALL_GLASS("🥛", "Petit verre", 100),
    CUP("☕", "Tasse", 250),
    FLASK("🧴", "Gourde", 500),
}
