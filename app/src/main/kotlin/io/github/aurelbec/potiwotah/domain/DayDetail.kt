package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import java.time.LocalTime

/** Une prise : sa journée, son heure, sa quantité et son contenant (null : contenant inconnu). */
data class Intake(
    val id: Long,
    val day: LocalDate,
    val time: LocalTime,
    val amountMl: Int,
    val vessel: Vessel?,
)

/** La fiche d'une journée dans l'onglet Stats : sa progression et chacune de ses prises. */
data class DayDetail(val progress: DayProgress, val intakes: List<Intake>) {
    /** Les prises dans l'ordre de la journée. */
    val chronological: List<Intake> get() = intakes.sortedBy { it.time }

    /** Le total bu après chaque prise : l'évolution de la journée. */
    val cumulative: List<Pair<LocalTime, Int>>
        get() = chronological.runningFold(LocalTime.MIDNIGHT to 0) { (_, total), intake ->
            intake.time to total + intake.amountMl
        }.drop(1)

    /** Combien de prises par contenant, du plus grand contenant au plus petit, les inconnus en dernier. */
    val countByVessel: List<Pair<Vessel?, Int>>
        get() = intakes.groupingBy { it.vessel }.eachCount().toList()
            .sortedByDescending { (vessel, _) -> vessel?.defaultMl ?: -1 }
}
