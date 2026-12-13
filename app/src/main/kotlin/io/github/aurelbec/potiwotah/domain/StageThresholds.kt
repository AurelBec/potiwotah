package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import java.util.TreeMap

/** Positions des cinq seuils. La sirène a un cran supplémentaire entre 100 et 101 %. */
@ConsistentCopyVisibility
data class StageThresholds private constructor(private val starts: List<Int>) {
    fun position(stage: MascotStage): Int = starts[stage.ordinal]

    /** null signifie « dès le premier ml au-dessus de l'objectif ». */
    fun percent(stage: MascotStage): Int? = when (val value = position(stage)) {
        ABOVE_GOAL -> null
        in 0..100 -> value
        else -> value - 1
    }

    fun startMl(stage: MascotStage, goalMl: Int): Int {
        val percent = percent(stage) ?: return goalMl + 1
        // Premier ml qui atteint le seuil, même quand le résultat n'est pas entier.
        return ((goalMl.toLong() * percent + 99) / 100).toInt()
    }

    fun stageAt(totalMl: Int, goalMl: Int): MascotStage {
        if (goalMl <= 0 || totalMl <= 0) return MascotStage.CACTUS
        return MascotStage.entries.last { totalMl >= startMl(it, goalMl) }
    }

    fun range(stage: MascotStage): IntRange {
        if (stage == MascotStage.CACTUS) return 0..0
        val min = starts[stage.ordinal - 1] + 1
        val max = if (stage == MascotStage.MERMAID) LAST_POSITION else minOf(100, starts[stage.ordinal + 1] - 1)
        return min..max
    }

    fun withPosition(stage: MascotStage, value: Int): StageThresholds {
        val updated = starts.toMutableList()
        updated[stage.ordinal] = value.coerceIn(range(stage))
        return StageThresholds(updated)
    }

    fun values(): List<Int> = starts.drop(1)

    companion object {
        // Position après 100 % sur le curseur. Elle représente « objectif + 1 ml », pas 101 %.
        private const val ABOVE_GOAL = 101
        private const val LAST_POSITION = 150 + 1
        val DEFAULT = StageThresholds(listOf(0, 20, 50, 70, 90, ABOVE_GOAL))

        fun from(values: List<Int>): StageThresholds? {
            val starts = listOf(0) + values
            if (starts.size != MascotStage.entries.size || starts.last() > LAST_POSITION) return null
            if (starts[MascotStage.CHAMPION.ordinal] > 100) return null
            if (!starts.zipWithNext().all { (a, b) -> a < b }) return null
            return StageThresholds(starts)
        }
    }
}

/** Une modification s'applique à partir de sa date, jamais aux journées précédentes. */
class StageHistory(changes: Map<LocalDate, StageThresholds>) {
    private val byDay = TreeMap(changes)

    fun on(day: LocalDate): StageThresholds = byDay.floorEntry(day)?.value ?: StageThresholds.DEFAULT
}
