package io.github.aurelbec.potiwotah.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.StageThresholds
import io.github.aurelbec.potiwotah.ui.Potichat
import io.github.aurelbec.potiwotah.ui.SingleLineValue
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import kotlin.math.roundToInt

private val thresholdSaver = listSaver<StageThresholds, Int>(
    save = { it.values() },
    restore = { StageThresholds.from(it) },
)

@Composable
internal fun StageThresholdDialog(
    today: DayProgress,
    appearance: Appearance,
    onDismiss: () -> Unit,
    onSave: (StageThresholds) -> Unit,
) {
    var draft by rememberSaveable(today.day, stateSaver = thresholdSaver) { mutableStateOf(today.thresholds) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).padding(12.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    Text("Seuils de changement", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Choisis à quel pourcentage chaque chat apparaît. Ton objectif reste à ${formatMl(today.goalMl)}. Les jours passés gardent leurs seuils.",
                        modifier = Modifier.padding(vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    MascotStage.entries.forEach { stage ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        StageRow(stage, appearance, today.goalMl, draft) { value ->
                            draft = draft.withPosition(stage, value)
                        }
                    }
                    TextButton(onClick = { draft = StageThresholds.DEFAULT }) {
                        Text("Rétablir les seuils par défaut")
                    }
                }
                HorizontalDivider()
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss) { Text("Annuler") }
                    Button(onClick = { onSave(draft) }) { Text("Enregistrer") }
                }
            }
        }
    }
}

@Composable
private fun StageRow(
    stage: MascotStage,
    appearance: Appearance,
    goalMl: Int,
    thresholds: StageThresholds,
    change: (Int) -> Unit,
) {
    val value = thresholds.position(stage)
    val percent = thresholds.percent(stage)?.let { "$it %" } ?: "> 100 %"
    val first = thresholds.startMl(stage, goalMl)
    val next = MascotStage.entries.getOrNull(stage.ordinal + 1)
    val interval = if (next == null) "Dès ${formatMl(first)}"
        else "${formatNumber(first)} – ${formatMl(thresholds.startMl(next, goalMl) - 1)}"
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Potichat(stage, appearance, Modifier.size(50.dp))
        Column(Modifier.weight(1f)) {
            SingleLineValue(stage.label, MaterialTheme.typography.titleMedium)
            SingleLineValue(interval, MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        }
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            SingleLineValue(percent, MaterialTheme.typography.titleMedium, Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
        }
    }
    if (stage == MascotStage.CACTUS) return
    val range = thresholds.range(stage)
    val slider = remember(range) {
        SliderState(value.toFloat(), 0, range.first.toFloat()..maxOf(range.first + 1, range.last).toFloat())
    }
    SideEffect { slider.value = value.toFloat() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(
            enabled = value > range.first,
            onClick = { change(value - 1) },
            modifier = Modifier.semantics { contentDescription = "Avancer le passage au ${stage.label}" },
        ) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Slider(
            modifier = Modifier.weight(1f).semantics {
                contentDescription = "Seuil du ${stage.label}"
                stateDescription = percent
            },
            state = slider,
            enabled = range.first < range.last,
            onValueChange = { change(it.roundToInt()) },
        )
        FilledTonalIconButton(
            enabled = value < range.last,
            onClick = { change(value + 1) },
            modifier = Modifier.semantics { contentDescription = "Retarder le passage au ${stage.label}" },
        ) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}
