package io.github.aurelbec.potiwotah.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.Moment
import io.github.aurelbec.potiwotah.domain.PhraseBook
import io.github.aurelbec.potiwotah.domain.PhraseTheme
import io.github.aurelbec.potiwotah.ui.art

@Composable
internal fun PhraseDialog(
    book: PhraseBook,
    appearance: Appearance,
    update: ((PhraseBook) -> PhraseBook) -> Unit,
    close: () -> Unit,
) {
    var stage by rememberSaveable { mutableStateOf<MascotStage?>(null) }
    var filter by rememberSaveable { mutableStateOf<PhraseTheme?>(null) }
    var editing by rememberSaveable { mutableStateOf<Moment?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme
    val entries = book.all.filter { it.stage == stage && (filter == null || it.theme == filter) }.groupBy { it.moment }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).padding(10.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Phrases ${appearance.ofCat}", style = MaterialTheme.typography.titleLarge)
                PhraseScope(stage) { stage = it }
                ThemePicker(filter, allowAll = true) { filter = it }
                key(stage, filter) {
                    LazyColumn(Modifier.weight(1f, fill = false)) {
                        item {
                            Text(
                                "${appearance.name} pioche parmi les phrases cochées de « Tous les chats » et de son stade.",
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                            )
                        }
                        Moment.entries.forEach { moment ->
                            item {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(moment.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = { editingId = null; editing = moment }) { Text("+ Ajouter") }
                                }
                            }
                            items(entries[moment].orEmpty(), key = { it.id }) { phrase ->
                                val active = phrase.id !in book.disabled
                                val line = appearance.personalize(phrase.text)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        Modifier.weight(1f).heightIn(min = 48.dp).toggleable(
                                            value = active, role = Role.Checkbox, interactionSource = null, indication = null,
                                        ) { update { it.toggle(phrase.id) } }.padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Checkbox(checked = active, onCheckedChange = null)
                                        Column {
                                            Text(
                                                line, style = MaterialTheme.typography.bodyMedium,
                                                color = if (active) colors.onSurface else colors.onSurfaceVariant,
                                            )
                                            if (filter == null && phrase.theme != PhraseTheme.GENERAL) {
                                                Text(phrase.theme.label, style = MaterialTheme.typography.labelSmall, color = colors.primary)
                                            }
                                        }
                                    }
                                    if (phrase in book.custom) {
                                        PhraseAction(R.drawable.ic_edit, "Modifier « $line »", colors.primary) {
                                            editingId = phrase.id
                                            editing = moment
                                        }
                                        PhraseAction(R.drawable.ic_delete, "Supprimer « $line »", colors.error) {
                                            removing = phrase.id
                                        }
                                    }
                                }
                                HorizontalDivider(color = colors.outlineVariant)
                            }
                        }
                    }
                }
                Button(onClick = close, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Terminé") }
            }
        }
        editing?.let { moment ->
            val id = editingId
            var theme by rememberSaveable(id) {
                mutableStateOf(book.custom.find { it.id == id }?.theme ?: filter ?: PhraseTheme.GENERAL)
            }
            var field by rememberSaveable(id, stateSaver = TextFieldValue.Saver) {
                val initial = book.custom.find { it.id == id }?.text.orEmpty()
                mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
            }
            val text = field.text
            val preview = appearance.personalize(text)
            val length = maxOf(text.length, preview.length)
            AlertDialog(
                onDismissRequest = { editing = null },
                title = { Text(if (id == null) "Nouvelle phrase" else "Modifier ma phrase") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${stage?.label ?: "Tous les chats"} · ${moment.label}")
                        ThemePicker(theme, allowAll = false) { theme = it ?: PhraseTheme.GENERAL }
                        OutlinedTextField(
                            value = field,
                            onValueChange = { field = it.copy(text = it.text.replace('\n', ' ')) },
                            label = { Text("Ta phrase") },
                            minLines = 2, maxLines = 4,
                            isError = length > PhraseBook.MAX_LENGTH,
                            supportingText = { Text("$length / ${PhraseBook.MAX_LENGTH}") },
                        )
                        TextButton(onClick = {
                            val start = field.selection.min
                            val token = Appearance.NAME_TOKEN
                            field = TextFieldValue(
                                text.replaceRange(start, field.selection.max, token),
                                TextRange(start + token.length),
                            )
                        }) { Text("Insérer le nom · ${Appearance.NAME_TOKEN}") }
                        if (Appearance.NAME_TOKEN in text) {
                            Text(preview, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = text.isNotBlank() && length <= PhraseBook.MAX_LENGTH,
                        onClick = {
                            val scope = stage
                            val input = text
                            val selection = theme
                            update { it.save(id, moment, scope, input, selection) }
                            if (filter != null) filter = selection
                            editing = null
                        },
                    ) { Text("Enregistrer") }
                },
                dismissButton = { TextButton(onClick = { editing = null }) { Text("Annuler") } },
            )
        }
        book.custom.find { it.id == removing }?.let { phrase ->
            AlertDialog(
                onDismissRequest = { removing = null },
                title = { Text("Supprimer cette phrase ?") },
                text = { Text(appearance.personalize(phrase.text)) },
                confirmButton = {
                    TextButton(onClick = { update { it.delete(phrase.id) }; removing = null }) {
                        Text("Supprimer", color = colors.error)
                    }
                },
                dismissButton = { TextButton(onClick = { removing = null }) { Text("Annuler") } },
            )
        }
    }
}

@Composable
private fun PhraseScope(stage: MascotStage?, select: (MascotStage?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.padding(vertical = 10.dp)) {
        Surface(
            onClick = { open = true }, color = colors.secondaryContainer,
            border = BorderStroke(2.dp, colors.onSurface), shape = RoundedCornerShape(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(painterResource(stage?.art?.badge ?: R.drawable.menu_kitten), null, Modifier.size(42.dp))
                Text(stage?.label ?: "Tous les chats", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text("▾")
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (listOf(null) + MascotStage.entries).forEach { option ->
                DropdownMenuItem(
                    text = { Text(option?.label ?: "Tous les chats") },
                    leadingIcon = {
                        Image(painterResource(option?.art?.badge ?: R.drawable.menu_kitten), null, Modifier.size(36.dp))
                    },
                    onClick = { select(option); open = false },
                )
            }
        }
    }
}

@Composable
private fun PhraseAction(icon: Int, description: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp)
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), description, Modifier.size(22.dp), tint = tint)
    }
}

@Composable
private fun ThemePicker(selected: PhraseTheme?, allowAll: Boolean, choose: (PhraseTheme?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected?.label ?: "Toutes les ambiances", Modifier.weight(1f))
            Text("▾")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (allowAll) {
                DropdownMenuItem(text = { Text("Toutes les ambiances") }, onClick = { choose(null); open = false })
            }
            PhraseTheme.entries.forEach { theme ->
                val heading = when (theme) {
                    PhraseTheme.WINTER -> "Saisons"
                    PhraseTheme.DAWN -> "Moments de la journée"
                    PhraseTheme.CHRISTMAS -> "Fêtes"
                    else -> null
                }
                if (heading != null) {
                    HorizontalDivider()
                    Text(heading, Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                DropdownMenuItem(text = { Text(theme.label) }, onClick = { choose(theme); open = false })
            }
        }
    }
}
