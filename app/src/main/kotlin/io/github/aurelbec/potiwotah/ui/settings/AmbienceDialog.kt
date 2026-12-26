package io.github.aurelbec.potiwotah.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.aurelbec.potiwotah.domain.Ambience
import io.github.aurelbec.potiwotah.domain.AmbienceSettings
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.ui.LocalAmbiences
import io.github.aurelbec.potiwotah.ui.Scenery
import java.time.Month
import java.time.MonthDay
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun AmbienceDialog(appearance: Appearance, update: ((Appearance) -> Appearance) -> Unit, close: () -> Unit) {
    val settings = appearance.ambience
    fun change(edit: AmbienceSettings.() -> AmbienceSettings) {
        update { it.copy(ambience = it.ambience.edit()) }
    }
    var picking by rememberSaveable { mutableStateOf(false) }
    Dialog(onDismissRequest = close) {
        Surface(shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Fêtes et saisons", style = MaterialTheme.typography.headlineSmall)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    LocalAmbiences.current.scenery?.let { current ->
                        SceneBanner(current, appearance.animations)
                    }
                    if (settings.scenery || settings.phrases) {
                        ScenePreview(settings.simulation) { selection ->
                            change { copy(simulation = selection) }
                        }
                    }
                    SwitchRow("Décor de l’appli", "Accueil, menus et widget au fil des saisons et des heures", settings.scenery) {
                        change { copy(scenery = it) }
                    }
                    SwitchRow("Ambiance des chats", "Pour les futurs accessoires. Aucun changement visuel pour le moment.", settings.cats) {
                        change { copy(cats = it) }
                    }
                    SwitchRow("Phrases d’ambiance", "Selon la saison, l’heure et les fêtes", settings.phrases) {
                        change { copy(phrases = it) }
                    }
                    HorizontalDivider()
                    SwitchRow("Fêtes automatiques", "Noël, Nouvel An, Saint-Valentin, Pâques, 14 juillet, Halloween et anniversaire", settings.celebrations) {
                        change { copy(celebrations = it) }
                    }
                    Text("Anniversaire", style = MaterialTheme.typography.titleMedium)
                    Text("Prioritaire si une autre fête tombe le même jour.", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { picking = true }, modifier = Modifier.weight(1f)) {
                            Text(settings.birthday?.let { "${it.dayOfMonth} ${it.month.label()}" } ?: "Choisir une date")
                        }
                        if (settings.birthday != null) {
                            TextButton(onClick = { change { copy(birthday = null) } }) { Text("Effacer") }
                        }
                    }
                }
                Button(onClick = close, modifier = Modifier.fillMaxWidth()) { Text("Terminé") }
            }
        }
    }
    if (picking) {
        BirthdayPicker(settings.birthday, { picking = false }) {
            change { copy(birthday = it) }
            picking = false
        }
    }
}

private fun Month.label() = getDisplayName(TextStyle.FULL, Locale.FRENCH)

@Composable
private fun BirthdayPicker(initial: MonthDay?, dismiss: () -> Unit, save: (MonthDay) -> Unit) {
    val date = initial ?: MonthDay.now()
    var month by rememberSaveable { mutableStateOf(date.month) }
    var day by rememberSaveable { mutableIntStateOf(date.dayOfMonth) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("Anniversaire") },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceMenu(day.toString(), (1..month.maxLength()).map { it.toString() }) { day = it + 1 }
                ChoiceMenu(month.label(), Month.entries.map { it.label() }) {
                    month = Month.of(it + 1)
                    day = day.coerceAtMost(month.maxLength())
                }
            }
        },
        confirmButton = { TextButton(onClick = { save(MonthDay.of(month, day)) }) { Text("Valider") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Annuler") } },
    )
}

@Composable
internal fun ChoiceMenu(value: String, choices: List<String>, choose: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, contentPadding = PaddingValues(10.dp)) { Text("$value ▾") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            choices.forEachIndexed { index, label ->
                DropdownMenuItem(text = { Text(label) }, onClick = { choose(index); open = false })
            }
        }
    }
}

@Composable
internal fun SceneBanner(scene: Ambience, animate: Boolean) {
    Scenery(
        scene, animate,
        Modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(16.dp)),
        compact = true,
    )
}
