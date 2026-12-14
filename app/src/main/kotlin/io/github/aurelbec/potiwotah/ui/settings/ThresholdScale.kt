package io.github.aurelbec.potiwotah.ui.settings

import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.StageThresholds

/** La graduation exacte et la position du portrait peuvent différer quand les seuils sont proches. */
internal class ThresholdScale(
    private val thresholds: StageThresholds,
    private val height: Float,
    spacing: Float,
) {
    private val ceiling = thresholds.percent(MascotStage.MERMAID) ?: 100
    private val positions = MascotStage.entries.map { stage -> (thresholds.percent(stage) ?: 100) * height / ceiling }
    private val portraits = positions.toMutableList()

    init {
        // Sur chaque côté on part du chat fixe et on réserve la place des suivants.
        spread(listOf(MascotStage.CACTUS, MascotStage.PIRATE, MascotStage.CHAMPION), spacing, false)
        spread(listOf(MascotStage.MERMAID, MascotStage.FISH, MascotStage.CAMEL), spacing, true)
    }

    private fun spread(stages: List<MascotStage>, spacing: Float, fromTop: Boolean) {
        var previous = 0f
        for (i in 1..stages.lastIndex) {
            val index = stages[i].ordinal
            val distance = if (fromTop) height - positions[index] else positions[index]
            previous = distance.coerceIn(previous + spacing, height - (stages.lastIndex - i) * spacing)
            portraits[index] = if (fromTop) height - previous else previous
        }
    }

    fun level(stage: MascotStage): Float = positions[stage.ordinal] / height
    fun portraitOffset(stage: MascotStage): Float = height - portraits[stage.ordinal]
    fun drag(position: Float, deltaY: Float, stage: MascotStage): Float {
        val range = thresholds.range(stage)
        return (position - deltaY * ceiling / height).coerceIn(range.first.toFloat(), range.last.toFloat())
    }
}
