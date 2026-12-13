package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate

/** Une journée : ce qui a été bu, comparé à l'objectif en vigueur ce jour-là. */
data class DayProgress(
    val day: LocalDate,
    val totalMl: Int,
    val goalMl: Int,
    val thresholds: StageThresholds = StageThresholds.DEFAULT,
) {
    val fraction: Float get() = if (goalMl <= 0) 0f else totalMl.toFloat() / goalMl
    val percent: Int get() = if (goalMl <= 0) 0 else totalMl * 100 / goalMl
    val goalReached: Boolean get() = goalMl > 0 && totalMl >= goalMl
    val stage: MascotStage get() = thresholds.stageAt(totalMl, goalMl)
}

/** Le stade du potichat, déduit de la progression de la journée (spec § Onglet 1). */
enum class MascotStage(val emoji: String, val label: String) {
    CACTUS("🌵", "Chat-Cactus"),
    CAMEL("🐪", "Chat-Chameau"),
    PIRATE("🏴‍☠️", "Chat-Pirate"),
    FISH("🐟", "Chat-Poisson"),
    CHAMPION("🥇", "Chat-Champion"),
    MERMAID("🧜‍♀️", "Chat-Sirène"),
    ;

    companion object {
        fun of(totalMl: Int, goalMl: Int): MascotStage = StageThresholds.DEFAULT.stageAt(totalMl, goalMl)
    }
}

/**
 * Les contenants de l'ajout rapide. Leur quantité se règle dans les réglages ([QuickAdd]) ;
 * [defaultMl] est celle de la spec.
 */
enum class Vessel(val emoji: String, val label: String, val plural: String, val defaultMl: Int) {
    SMALL_GLASS("🥛", "Petit verre", "petits verres", 100),
    CUP("☕", "Tasse", "tasses", 250),
    FLASK("🧴", "Gourde", "gourdes", 500),
    ;

    companion object {
        /** Le contenant enregistré sous [name], ou null (prise sans contenant connu). */
        fun fromName(name: String?): Vessel? = entries.firstOrNull { it.name == name }

        /** Le contenant dont la quantité par défaut vaut [amountMl], pour les prises écrites sans contenant. */
        fun withDefaultAmount(amountMl: Int): Vessel? = entries.firstOrNull { it.defaultMl == amountMl }
    }
}
