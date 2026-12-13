@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.aurelbec.potiwotah.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.BuildConfig
import io.github.aurelbec.potiwotah.data.HistoryExporter
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.debug.DebugTools
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.CatStyle
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.ui.Potichat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.GoalHistory
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.ReminderMessages
import io.github.aurelbec.potiwotah.domain.ReminderMode
import io.github.aurelbec.potiwotah.domain.ReminderSchedule
import io.github.aurelbec.potiwotah.domain.ThemeMode
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import io.github.aurelbec.potiwotah.reminders.Reminders
import io.github.aurelbec.potiwotah.ui.EmojiBadge
import io.github.aurelbec.potiwotah.ui.PotiCard
import io.github.aurelbec.potiwotah.ui.SectionTitle
import io.github.aurelbec.potiwotah.ui.debug.DebugSection
import io.github.aurelbec.potiwotah.ui.formatHour
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val today: DayProgress,
    val schedule: ReminderSchedule,
    val quickAdd: QuickAdd,
    val appearance: Appearance,
)

class SettingsViewModel(
    private val hydration: HydrationRepository,
    private val reminders: Reminders,
    private val preferences: UserPreferences,
    private val exporter: HistoryExporter,
) : ViewModel() {
    val state: StateFlow<SettingsUiState?> = combine(
        hydration.observeToday(),
        reminders.schedule,
        preferences.quickAdd,
        preferences.appearance,
    ) { today, schedule, quickAdd, appearance -> SettingsUiState(today, schedule, quickAdd, appearance) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    fun changeGoal(deltaMl: Int) {
        val current = state.value?.today?.goalMl ?: return
        viewModelScope.launch { hydration.setGoal(current + deltaMl) }
    }

    fun updateSchedule(transform: (ReminderSchedule) -> ReminderSchedule) {
        viewModelScope.launch { reminders.updateSchedule(transform) }
    }

    fun updateQuickAdd(transform: (QuickAdd) -> QuickAdd) {
        viewModelScope.launch { preferences.updateQuickAdd(transform) }
    }

    fun updateAppearance(transform: (Appearance) -> Appearance) {
        viewModelScope.launch { preferences.updateAppearance(transform) }
    }

    fun export(uri: Uri) {
        viewModelScope.launch {
            _exportStatus.value = runCatching { exporter.exportTo(uri) }.fold(
                onSuccess = { "✓ $it prise${if (it > 1) "s" else ""} exportée${if (it > 1) "s" else ""}" },
                onFailure = { "✗ Export impossible : ${it.message}" },
            )
        }
    }

    fun channelSettingsIntent() = reminders.channelSettingsIntent()
}

/** Les pages ouvertes depuis les tuiles du sommaire. */
private enum class SettingsPage(val emoji: String, val title: String) {
    REMINDERS("🔔", "Rappels"),
    QUICK_ADD("🥤", "Ajout rapide"),
    AMBIANCE("🐱", "Potichat et ambiance"),
    WIDGET("🧩", "Widget"),
    DATA("💾", "Données"),
    ABOUT("ℹ️", "À propos"),
}

/** [debugTools] n'est fourni que dans les builds debug. */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, debugTools: DebugTools? = null) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    BackHandler(enabled = page != null) { page = null }
    val current = state ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val open = page
        if (open == null) {
            Text("Réglages", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            CatStylePicker(current.appearance.catStyle) { style ->
                viewModel.updateAppearance { it.copy(catStyle = style) }
            }
            ProgramCard(current, onGoalChange = viewModel::changeGoal)
            SettingsPage.entries.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { item ->
                        Tile(item, summary(item, current), onClick = { page = item }, modifier = Modifier.weight(1f))
                    }
                }
            }
            debugTools?.let { tools -> PotiCard { DebugSection(tools) } }
        } else {
            TextButton(onClick = { page = null }) { Text("‹ Réglages", fontWeight = FontWeight.ExtraBold) }
            Text(open.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            PotiCard {
                when (open) {
                    SettingsPage.REMINDERS -> RemindersPage(current, viewModel)
                    SettingsPage.QUICK_ADD -> QuickAddPage(current.quickAdd, viewModel::updateQuickAdd)
                    SettingsPage.AMBIANCE -> AmbiancePage(current.appearance, viewModel::updateAppearance)
                    SettingsPage.WIDGET -> WidgetPage(current, viewModel::updateAppearance)
                    SettingsPage.DATA -> DataPage(viewModel)
                    SettingsPage.ABOUT -> AboutPage()
                }
            }
        }
    }
}

// ---------- Sommaire ----------

@Composable
private fun ProgramCard(state: SettingsUiState, onGoalChange: (Int) -> Unit) {
    PotiCard(color = MaterialTheme.colorScheme.primary) {
        val onColor = MaterialTheme.colorScheme.onPrimary
        Text("Ton programme", color = onColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(
            "${formatMl(state.today.goalMl)} par jour. ${reminderSentence(state.schedule)}. " +
                "${Appearance.displayName(state.appearance.catName)} veille.",
            color = onColor,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            fontWeight = FontWeight.Bold,
        )
        Stepper(
            value = formatNumber(state.today.goalMl),
            unit = "ml par jour",
            stepLabel = "${GoalHistory.STEP_ML} ml",
            onMinus = { onGoalChange(-GoalHistory.STEP_ML) },
            onPlus = { onGoalChange(GoalHistory.STEP_ML) },
            contentColor = onColor,
            buttonColor = onColor.copy(alpha = 0.2f),
        )
    }
}

@Composable
private fun Tile(page: SettingsPage, summary: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 120.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            EmojiBadge(page.emoji, 36.dp)
            Text(page.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun summary(page: SettingsPage, state: SettingsUiState): String = when (page) {
    SettingsPage.REMINDERS -> reminderSentence(state.schedule)
    SettingsPage.QUICK_ADD -> Vessel.entries.joinToString(" · ") { formatNumber(state.quickAdd.amountOf(it)) } + " ml"
    SettingsPage.AMBIANCE ->
        "${Appearance.displayName(state.appearance.catName)} · thème ${state.appearance.theme.label.lowercase(Locale.FRENCH)}"
    SettingsPage.WIDGET -> state.quickAdd.widgetVessels.joinToString(" · ") { "+${formatNumber(state.quickAdd.amountOf(it))}" }
    SettingsPage.DATA -> "Export CSV, sauvegarde"
    SettingsPage.ABOUT -> "Version ${BuildConfig.VERSION_NAME}"
}

private fun reminderSentence(schedule: ReminderSchedule): String {
    if (!schedule.enabled) return "Rappels coupés"
    val count = schedule.times.size
    return when (schedule.mode) {
        ReminderMode.DEFAULT -> "$count rappels, de 10 h à 18 h"
        ReminderMode.CUSTOM -> if (count == 0) "Aucune heure de rappel choisie" else "$count rappel${if (count > 1) "s" else ""} à heures choisies"
        ReminderMode.INTERVAL ->
            "Un rappel toutes les ${intervalLabel(schedule.intervalMinutes)}, de ${formatHour(schedule.intervalStart)} à ${formatHour(schedule.intervalEnd)}"
    }
}

private fun intervalLabel(minutes: Int): String =
    if (minutes % 60 == 0) "${minutes / 60} h" else "${minutes / 60} h ${(minutes % 60).toString().padStart(2, '0')}"

// ---------- Rappels ----------

@Composable
private fun RemindersPage(state: SettingsUiState, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val schedule = state.schedule
    val update = viewModel::updateSchedule
    // Si la permission est refusée, le programme reste enregistré : les rappels sont juste muets.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var picking by remember { mutableStateOf<TimeTarget?>(null) }

    SwitchRow(
        label = "Rappels « Bois de l'eau »",
        description = if (schedule.enabled) nextReminderText(schedule) else "Désactivés",
        checked = schedule.enabled,
        onChange = { enabled ->
            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            if (enabled && needsPermission) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            update { it.copy(enabled = enabled) }
        },
    )
    if (!schedule.enabled) return

    Label("Quand")
    Segmented(
        options = ReminderMode.entries,
        selected = schedule.mode,
        label = { it.label },
        onSelect = { mode -> update { it.copy(mode = mode) } },
    )
    FlowRow(
        modifier = Modifier.padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (schedule.mode) {
            ReminderMode.DEFAULT -> schedule.times.forEach { Pill(formatHour(it)) }
            ReminderMode.CUSTOM -> {
                schedule.times.forEach { time ->
                    InputChip(
                        selected = false,
                        onClick = { update { it.copy(customTimes = it.customTimes - time) } },
                        label = { Text(formatHour(time), fontWeight = FontWeight.Bold) },
                        trailingIcon = { Text("×", fontSize = 18.sp) },
                        modifier = Modifier.semantics { contentDescription = "Retirer ${formatHour(time)}" },
                    )
                }
                AssistChip(onClick = { picking = TimeTarget.NEW_CUSTOM }, label = { Text("+ Ajouter") })
            }
            ReminderMode.INTERVAL -> {
                AssistChip(onClick = { picking = TimeTarget.INTERVAL_START }, label = { Text("De ${formatHour(schedule.intervalStart)}") })
                AssistChip(onClick = { picking = TimeTarget.INTERVAL_END }, label = { Text("à ${formatHour(schedule.intervalEnd)}") })
            }
        }
    }
    if (schedule.mode == ReminderMode.INTERVAL) {
        Label("Toutes les")
        Segmented(
            options = ReminderSchedule.INTERVAL_CHOICES,
            selected = schedule.intervalMinutes,
            label = ::intervalLabel,
            onSelect = { minutes -> update { it.copy(intervalMinutes = minutes) } },
        )
    }

    Label("Jours")
    DayToggles(schedule.days) { day ->
        update { it.copy(days = if (day in it.days) it.days - day else it.days + day) }
    }

    Spacer(Modifier.padding(top = 6.dp))
    SwitchRow(
        label = "Silence une fois l'objectif atteint",
        description = "Plus de rappel quand le bidon est plein",
        checked = schedule.quietOnceGoalReached,
        onChange = { value -> update { it.copy(quietOnceGoalReached = value) } },
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    SwitchRow(
        label = "Pas de rappel juste après une prise",
        description = "Sauté si tu as bu dans les 30 dernières minutes",
        checked = schedule.skipAfterRecentIntake,
        onChange = { value -> update { it.copy(skipAfterRecentIntake = value) } },
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    LinkRow(
        label = "Son et vibration",
        description = "Réglages Android de la notification",
        onClick = { context.startActivity(viewModel.channelSettingsIntent()) },
    )

    Label("Aperçu")
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                "Potiwotah · ${schedule.nextAfter(LocalDateTime.now())?.let { formatHour(it.toLocalTime()) } ?: "plus tard"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "${ReminderMessages.title(state.appearance.catName)} ${state.today.stage.emoji}",
                fontWeight = FontWeight.ExtraBold,
            )
            Text(ReminderMessages.forStage(state.today.stage), style = MaterialTheme.typography.bodyMedium)
        }
    }

    picking?.let { target ->
        val initial = when (target) {
            TimeTarget.NEW_CUSTOM -> LocalTime.of(10, 30)
            TimeTarget.INTERVAL_START -> schedule.intervalStart
            TimeTarget.INTERVAL_END -> schedule.intervalEnd
        }
        TimeDialog(initial = initial, onDismiss = { picking = null }) { time ->
            picking = null
            update {
                when (target) {
                    TimeTarget.NEW_CUSTOM -> it.copy(customTimes = (it.customTimes + time).distinct().sorted())
                    TimeTarget.INTERVAL_START -> it.copy(intervalStart = time)
                    TimeTarget.INTERVAL_END -> it.copy(intervalEnd = time)
                }
            }
        }
    }
}

private enum class TimeTarget { NEW_CUSTOM, INTERVAL_START, INTERVAL_END }

private fun nextReminderText(schedule: ReminderSchedule): String {
    val count = schedule.times.size
    val next = schedule.nextAfter(LocalDateTime.now()) ?: return "Aucun rappel programmé"
    val day = when (next.toLocalDate()) {
        LocalDate.now() -> ""
        LocalDate.now().plusDays(1) -> "demain "
        else -> next.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.FRENCH) + " "
    }
    return "$count par jour · prochain $day à ${formatHour(next.toLocalTime())}".replace("  ", " ")
}

@Composable
private fun DayToggles(active: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DayOfWeek.entries.forEach { day ->
            val on = day in active
            val name = day.getDisplayName(TextStyle.FULL, Locale.FRENCH)
            Surface(
                onClick = { onToggle(day) },
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .semantics {
                        contentDescription = name
                        stateDescription = if (on) "actif" else "inactif"
                    },
                shape = CircleShape,
                color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(day.getDisplayName(TextStyle.NARROW, Locale.FRENCH).uppercase(Locale.FRENCH), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    val picker = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onConfirm(LocalTime.of(picker.hour, picker.minute)) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
        text = { TimePicker(state = picker) },
    )
}

// ---------- Ajout rapide ----------

@Composable
private fun QuickAddPage(quickAdd: QuickAdd, update: ((QuickAdd) -> QuickAdd) -> Unit) {
    Vessel.entries.forEachIndexed { index, vessel ->
        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EmojiBadge(vessel.emoji, 36.dp)
            Column(Modifier.weight(1f)) {
                Text(vessel.label, fontWeight = FontWeight.Bold)
                FilterChip(
                    selected = vessel in quickAdd.onWidget,
                    onClick = { update { it.toggleWidget(vessel) } },
                    label = { Text("Widget") },
                )
            }
            Stepper(
                value = formatNumber(quickAdd.amountOf(vessel)),
                unit = "ml",
                stepLabel = "${QuickAdd.STEP_ML} ml",
                onMinus = { update { it.withAmount(vessel, it.amountOf(vessel) - QuickAdd.STEP_ML) } },
                onPlus = { update { it.withAmount(vessel, it.amountOf(vessel) + QuickAdd.STEP_ML) } },
                compact = true,
            )
        }
    }
    Help("Les trois boutons de l'accueil. Les deux marqués « Widget » deviennent ceux du widget.")
}

// ---------- Potichat et ambiance ----------

@Composable
private fun AmbiancePage(appearance: Appearance, update: ((Appearance) -> Appearance) -> Unit) {
    var name by rememberSaveable { mutableStateOf(appearance.catName) }
    OutlinedTextField(
        value = name,
        onValueChange = { typed ->
            name = typed.take(Appearance.MAX_NAME_LENGTH)
            update { it.copy(catName = name) }
        },
        label = { Text("Nom du potichat") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.padding(top = 6.dp))
    SwitchRow("Bulles d'encouragement", "Le potichat commente chaque prise", appearance.encouragements) { value ->
        update { it.copy(encouragements = value) }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    SwitchRow("Vibration", "Un petit retour à chaque prise", appearance.haptics) { value ->
        update { it.copy(haptics = value) }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    SwitchRow("Animations", "Le potichat et la vague dans le bidon", appearance.animations) { value ->
        update { it.copy(animations = value) }
    }
    Label("Thème")
    Segmented(
        options = ThemeMode.entries,
        selected = appearance.theme,
        label = { it.label },
        onSelect = { theme -> update { it.copy(theme = theme) } },
    )
}

// ---------- Widget ----------

@Composable
private fun WidgetPage(state: SettingsUiState, update: ((Appearance) -> Appearance) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF5E9DBE), Color(0xFF8FCDB4))))
            .padding(18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(
                modifier = Modifier.size(156.dp).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.appearance.widgetShowsCat) Potichat(state.today.stage, state.appearance.catStyle, Modifier.size(44.dp))
                Text(
                    "${state.today.totalMl} / ${state.today.goalMl} ml",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.quickAdd.widgetVessels.forEach { vessel ->
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary) {
                            Text(
                                "+${state.quickAdd.amountOf(vessel)}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.padding(top = 6.dp))
    SwitchRow("Afficher le potichat", "Il change de stade en direct", state.appearance.widgetShowsCat) { value ->
        update { it.copy(widgetShowsCat = value) }
    }
    Help(
        "Ses boutons sont les contenants marqués « Widget » dans Ajout rapide ; toucher le widget ouvre l'app. " +
            "Pour l'ajouter : appui long sur l'écran d'accueil, puis Widgets, puis Potiwotah.",
    )
}

// ---------- Données ----------

@Composable
private fun DataPage(viewModel: SettingsViewModel) {
    val status by viewModel.exportStatus.collectAsStateWithLifecycle()
    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::export)
    }
    Text("Exporter l'historique", fontWeight = FontWeight.Bold)
    Help("Un fichier CSV avec une ligne par prise : jour, heure, quantité, contenant. Il s'ouvre dans un tableur.")
    Button(onClick = { createFile.launch("potiwotah-${LocalDate.now()}.csv") }, modifier = Modifier.padding(top = 8.dp)) {
        Text("Exporter en CSV")
    }
    status?.let { Text(it, modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodySmall) }
    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
    Text("Sauvegarde Android", fontWeight = FontWeight.Bold)
    Help("L'historique et les réglages suivent la sauvegarde du téléphone, si elle est activée dans les réglages Android.")
}

// ---------- À propos ----------

@Composable
private fun AboutPage() {
    Text("Potiwotah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
    Text("Version ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}")
    Help("Installée hors Play Store : chaque nouvelle version s'installe par-dessus la précédente, sans perdre l'historique.")
}

// ---------- Briques des pages ----------

@Composable
private fun SwitchRow(label: String, description: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.Bold)
            description?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun LinkRow(label: String, description: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("›", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                icon = {},
            ) {
                Text(label(option), maxLines = 1, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun Stepper(
    value: String,
    unit: String,
    stepLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    compact: Boolean = false,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    buttonColor: Color = MaterialTheme.colorScheme.primaryContainer,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 8.dp)) {
        StepButton("−", "Moins $stepLabel", onMinus, buttonColor, contentColor, compact)
        Column(
            modifier = if (compact) Modifier.padding(horizontal = 4.dp) else Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                value,
                color = contentColor,
                style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(unit, color = contentColor.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
        }
        StepButton("+", "Plus $stepLabel", onPlus, buttonColor, contentColor, compact)
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit, color: Color, contentColor: Color, compact: Boolean) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(if (compact) 40.dp else 56.dp)
            .semantics { contentDescription = description },
        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = color,
            contentColor = if (color == MaterialTheme.colorScheme.primaryContainer) MaterialTheme.colorScheme.onPrimaryContainer else contentColor,
        ),
    ) {
        Text(symbol, fontSize = if (compact) 20.sp else 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Pill(text: String) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Help(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Start,
    )
}

@Composable
private fun CatStylePicker(selected: CatStyle, onChange: (CatStyle) -> Unit) {
    Text("Style du potichat", style = MaterialTheme.typography.titleLarge)
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CatStyle.entries.forEach { style ->
            val active = selected == style
            val colors = MaterialTheme.colorScheme
            Surface(
                modifier = Modifier.weight(1f).selectable(active, role = Role.RadioButton) { onChange(style) },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                color = if (active) colors.secondaryContainer else colors.surfaceContainerLow,
                border = BorderStroke(2.dp, if (active) colors.onSurface else colors.outlineVariant),
            ) {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Potichat(MascotStage.PIRATE, style, Modifier.size(88.dp))
                    Text(style.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
