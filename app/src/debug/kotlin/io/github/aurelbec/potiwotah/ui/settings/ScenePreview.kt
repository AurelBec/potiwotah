package io.github.aurelbec.potiwotah.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.aurelbec.potiwotah.domain.SceneSimulation
import io.github.aurelbec.potiwotah.domain.SceneTheme
import io.github.aurelbec.potiwotah.domain.SceneTime

private val themes = SceneTheme.entries.map {
    when (it) {
        SceneTheme.AUTO -> "Automatique"
        SceneTheme.WINTER -> "Hiver"
        SceneTheme.SPRING -> "Printemps"
        SceneTheme.SUMMER -> "Été"
        SceneTheme.AUTUMN -> "Automne"
        SceneTheme.CHRISTMAS -> "Noël"
        SceneTheme.NEW_YEAR -> "Nouvel An"
        SceneTheme.VALENTINE -> "Saint-Valentin"
        SceneTheme.EASTER -> "Pâques"
        SceneTheme.BASTILLE_DAY -> "14 juillet"
        SceneTheme.HALLOWEEN -> "Halloween"
        SceneTheme.BIRTHDAY -> "Anniversaire"
    }
}

private val times = SceneTime.entries.map {
    when (it) {
        SceneTime.AUTO -> "Heure locale"
        SceneTime.DAWN -> "Aube"
        SceneTime.NOON -> "Midi"
        SceneTime.DUSK -> "Crépuscule"
        SceneTime.NIGHT -> "Nuit"
    }
}

@Composable
internal fun ScenePreview(value: SceneSimulation, select: (SceneSimulation) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Ambiance", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        ChoiceMenu(themes[value.theme.ordinal], themes) { select(value.copy(theme = SceneTheme.entries[it])) }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Moment", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        ChoiceMenu(times[value.time.ordinal], times) { select(value.copy(time = SceneTime.entries[it])) }
    }
    if (value != SceneSimulation.Automatic) {
        Text("Simulation active dans l’appli et le widget.", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = { select(SceneSimulation.Automatic) }) { Text("Revenir en direct") }
    }
}
