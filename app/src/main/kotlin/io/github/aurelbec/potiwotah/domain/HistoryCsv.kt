package io.github.aurelbec.potiwotah.domain

import java.time.format.DateTimeFormatter

/** L'historique exporté depuis les réglages : une ligne par prise, lisible par un tableur. */
object HistoryCsv {
    const val HEADER = "jour,heure,quantite_ml,contenant"

    private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")

    fun format(intakes: List<Intake>): String = buildString {
        appendLine(HEADER)
        intakes.sortedWith(compareBy({ it.day }, { it.time })).forEach { intake ->
            appendLine("${intake.day},${intake.time.format(TimeFormat)},${intake.amountMl},${intake.vessel?.label.orEmpty()}")
        }
    }
}
