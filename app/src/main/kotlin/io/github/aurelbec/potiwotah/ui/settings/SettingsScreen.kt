@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.aurelbec.potiwotah.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.BuildConfig
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.data.HistoryExporter
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.debug.DebugTools
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.CatStyle
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.GoalHistory
import io.github.aurelbec.potiwotah.domain.Moment
import io.github.aurelbec.potiwotah.domain.PhraseBook
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.ReminderMessages
import io.github.aurelbec.potiwotah.domain.ReminderMode
import io.github.aurelbec.potiwotah.domain.ReminderSchedule
import io.github.aurelbec.potiwotah.domain.StageThresholds
import io.github.aurelbec.potiwotah.domain.ThemeMode
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import io.github.aurelbec.potiwotah.reminders.Reminders
import io.github.aurelbec.potiwotah.UpdateStatus
import io.github.aurelbec.potiwotah.ui.UpdateBadge
import io.github.aurelbec.potiwotah.ui.Chevron
import io.github.aurelbec.potiwotah.ui.PotiCard
import io.github.aurelbec.potiwotah.ui.SectionTitle
import io.github.aurelbec.potiwotah.ui.SingleLineValue
import io.github.aurelbec.potiwotah.ui.debug.DebugSection
import io.github.aurelbec.potiwotah.ui.formatHour
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import io.github.aurelbec.potiwotah.ui.picture
import io.github.aurelbec.potiwotah.ui.vibrateForIntake
import io.github.aurelbec.potiwotah.widget.WidgetLayout
import io.github.aurelbec.potiwotah.widget.widgetArt
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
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
    /** La dernière prise du jour. */
    val lastIntakeAt: LocalDateTime?,
    val schedule: ReminderSchedule,
    val quickAdd: QuickAdd,
    val appearance: Appearance,
    val phrases: PhraseBook,
)

class SettingsViewModel(
    private val hydration: HydrationRepository,
    private val reminders: Reminders,
    private val preferences: UserPreferences,
    private val exporter: HistoryExporter,
) : ViewModel() {
    val state: StateFlow<SettingsUiState?> = combine(
        hydration.observeTodayDetail(),
        reminders.schedule,
        preferences.quickAdd,
        preferences.appearance,
        preferences.phrases,
    ) { today, schedule, quickAdd, appearance, phrases ->
        val lastIntakeAt = today.intakes.lastOrNull()?.let { it.day.atTime(it.time) }
        SettingsUiState(today.progress, lastIntakeAt, schedule, quickAdd, appearance, phrases)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    fun changeGoal(deltaMl: Int) {
        viewModelScope.launch { hydration.changeGoal(deltaMl) }
    }

    fun updateSchedule(transform: (ReminderSchedule) -> ReminderSchedule) {
        viewModelScope.launch { reminders.updateSchedule(transform) }
    }

    fun updateQuickAdd(transform: (QuickAdd) -> QuickAdd) {
        viewModelScope.launch { preferences.updateQuickAdd(transform) }
    }

    fun updatePhrases(transform: (PhraseBook) -> PhraseBook) {
        viewModelScope.launch { preferences.updatePhrases(transform) }
    }

    fun updateAppearance(transform: (Appearance) -> Appearance) {
        viewModelScope.launch { preferences.updateAppearance(transform) }
    }

    fun setThresholds(thresholds: StageThresholds) {
        viewModelScope.launch { hydration.setThresholds(thresholds) }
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
    fun reminderAlerts() = reminders.alerts()
    suspend fun testReminder() = reminders.sendNow()
}

/** Les pages ouvertes depuis les tuiles du sommaire. */
private enum class SettingsPage(val icon: Int, private val title: String) {
    REMINDERS(R.drawable.menu_bell, "Rappels"),
    QUICK_ADD(R.drawable.glass, "Ajout rapide"),
    AMBIANCE(R.drawable.menu_kitten, "{nom} et ambiance"),
    WIDGET(R.drawable.menu_widget, "Widget"),
    DATA(R.drawable.menu_data, "Données"),
    ABOUT(R.drawable.menu_info, "À propos");

    fun title(appearance: Appearance) = appearance.personalize(title)
}

/**
 * [bottomInset] laisse la fin de la page défiler au-dessus de la mer et des onglets.
 * [debugTools] n'est fourni que dans les builds debug.
 */
@Composable
internal fun SettingsScreen(viewModel: SettingsViewModel, bottomInset: Dp, update: UpdateStatus, debugTools: DebugTools? = null) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf<SettingsPage?>(null) }
    BackHandler(enabled = page != null) { page = null }
    val current = state ?: return
    val menuScroll = rememberScrollState()
    val scroll = if (page == null) menuScroll else rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp)
            .padding(bottom = bottomInset),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val open = page
        if (open == null) {
            io.github.aurelbec.potiwotah.ui.SceneryTitle("Réglages")
            ProgramCard(current, onGoalChange = viewModel::changeGoal)
            SettingsPage.entries.forEach { item ->
                val available = update.version.takeIf { item == SettingsPage.ABOUT }
                Tile(
                    item, current.appearance,
                    available?.let { "Version $it disponible" } ?: summary(item, current),
                    hasUpdate = available != null,
                    onClick = { page = item },
                )
            }
            debugTools?.let { tools -> PotiCard { DebugSection(tools) } }
        } else {
            TextButton(onClick = { page = null }) {
                Chevron(back = true)
                Text("Réglages", fontWeight = FontWeight.ExtraBold)
            }
            Text(open.title(current.appearance), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            PotiCard {
                when (open) {
                    SettingsPage.REMINDERS -> RemindersPage(current, viewModel)
                    SettingsPage.QUICK_ADD -> QuickAddPage(current.quickAdd, viewModel::updateQuickAdd)
                    SettingsPage.AMBIANCE -> AmbiancePage(current, viewModel::updateAppearance, viewModel::setThresholds, viewModel::updatePhrases)
                    SettingsPage.WIDGET -> WidgetPage(current, viewModel::updateAppearance)
                    SettingsPage.DATA -> DataPage(viewModel)
                    SettingsPage.ABOUT -> AboutPage(update.version, update.page)
                }
            }
        }
    }
}

// ---------- Sommaire ----------

@Composable
private fun ProgramCard(state: SettingsUiState, onGoalChange: (Int) -> Unit) {
    PotiCard(color = MaterialTheme.colorScheme.primaryContainer) {
        val onColor = MaterialTheme.colorScheme.onPrimaryContainer
        Text("Ton programme", color = onColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        Text(
            "${formatMl(state.today.goalMl)} par jour. ${reminderSentence(state.schedule)}. " +
                "${state.appearance.name} veille.",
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
            buttonColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
    }
}

@Composable
private fun Tile(page: SettingsPage, appearance: Appearance, summary: String, hasUpdate: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = RoundedCornerShape(15.dp), color = when (page) {
                SettingsPage.REMINDERS, SettingsPage.AMBIANCE -> MaterialTheme.colorScheme.tertiaryContainer
                SettingsPage.WIDGET, SettingsPage.ABOUT -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.primaryContainer
            }) {
                Image(painterResource(page.icon), null, Modifier.size(50.dp).padding(5.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(page.title(appearance), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (hasUpdate) UpdateBadge()
            Chevron()
        }
    }
}

private fun summary(page: SettingsPage, state: SettingsUiState): String = when (page) {
    SettingsPage.REMINDERS -> reminderSentence(state.schedule)
    SettingsPage.QUICK_ADD -> Vessel.entries.joinToString(" · ") { formatNumber(state.quickAdd.amountOf(it)) } + " ml"
    SettingsPage.AMBIANCE ->
        "${state.appearance.catStyle.label} · thème ${state.appearance.theme.label.lowercase(Locale.FRENCH)}"
    SettingsPage.WIDGET -> "Progression · ${state.appearance.widgetButtons.size}/3 boutons actifs"
    SettingsPage.DATA -> "Export CSV, sauvegarde"
    SettingsPage.ABOUT -> "Version ${BuildConfig.VERSION_NAME}"
}

internal fun reminderSentence(schedule: ReminderSchedule): String {
    if (!schedule.enabled) return "Rappels coupés"
    val count = schedule.times.size
    if (schedule.mode == ReminderMode.CUSTOM && count == 0) return "Aucune heure de rappel choisie"
    if (schedule.nextAfter(ZonedDateTime.now(), lastIntakeAt = null) == null) return "Aucun rappel programmé"
    return when (schedule.mode) {
        ReminderMode.CUSTOM -> "$count rappel${if (count > 1) "s" else ""} à heures choisies"
        ReminderMode.INTERVAL ->
            "Un rappel toutes les ${intervalLabel(schedule.intervalMinutes)}, de ${formatHour(schedule.intervalStart)} à ${formatHour(schedule.intervalEnd)}"
        ReminderMode.INTAKE ->
            "Un rappel ${intervalLabel(schedule.intervalMinutes)} après chaque prise, de ${formatHour(schedule.intervalStart)} à ${formatHour(schedule.intervalEnd)}"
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
        description = if (schedule.enabled) nextReminderText(schedule, state.lastIntakeAt) else "Désactivés",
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
            ReminderMode.INTERVAL, ReminderMode.INTAKE -> {
                AssistChip(onClick = { picking = TimeTarget.INTERVAL_START }, label = { Text("De ${formatHour(schedule.intervalStart)}") })
                AssistChip(onClick = { picking = TimeTarget.INTERVAL_END }, label = { Text("à ${formatHour(schedule.intervalEnd)}") })
            }
        }
    }
    if (schedule.mode != ReminderMode.CUSTOM) {
        Label(if (schedule.mode == ReminderMode.INTAKE) "Après une prise, puis toutes les" else "Toutes les")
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
    if (schedule.mode != ReminderMode.INTAKE) {
        SwitchRow(
            label = "Pas de rappel juste après une prise",
            description = "Sauté si tu as bu dans les 30 dernières minutes",
            checked = schedule.skipAfterRecentIntake,
            onChange = { value -> update { it.copy(skipAfterRecentIntake = value) } },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
    ReminderAlerts(viewModel)

    Label("Aperçu")
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(painterResource(R.drawable.ic_notification), null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    "Potiwotah · ${schedule.nextAfter(ZonedDateTime.now(), state.lastIntakeAt)?.let { formatHour(it.toLocalTime()) } ?: "plus tard"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "${ReminderMessages.title(state.appearance.catName)} ${state.today.stage.emoji}",
                fontWeight = FontWeight.ExtraBold,
            )
            state.phrases.choices(Moment.REMINDER, state.today.stage).firstOrNull()?.let(state.appearance::personalize)?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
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

@Composable
private fun ReminderAlerts(viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<Reminders.Alerts?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { status = viewModel.reminderAlerts() }
    val alerts = status ?: return
    val description = when {
        !alerts.allowed -> "Notifications bloquées. Touche ici pour les autoriser dans Android."
        else -> {
            val importance = if (alerts.highImportance) "Importance élevée" else "Importance à augmenter pour la bannière"
            val vibration = if (alerts.vibrates) "vibration activée" else "vibration désactivée"
            "$importance · $vibration"
        }
    }
    LinkRow("Bannière, son et vibration", description) {
        context.startActivity(viewModel.channelSettingsIntent())
    }
    if (alerts.allowed) {
        TextButton(onClick = {
            scope.launch {
                if (!viewModel.testReminder()) status = viewModel.reminderAlerts()
            }
        }) { Text("Tester un rappel maintenant") }
    }
}

private fun nextReminderText(schedule: ReminderSchedule, lastIntakeAt: LocalDateTime?): String {
    val next = schedule.nextAfter(ZonedDateTime.now(), lastIntakeAt) ?: return "Aucun rappel programmé"
    val day = when (next.toLocalDate()) {
        LocalDate.now() -> ""
        LocalDate.now().plusDays(1) -> "demain "
        else -> next.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.FRENCH) + " "
    }
    // En mode Prise, le nombre de rappels dépend des prises de la journée.
    val count = if (schedule.mode == ReminderMode.INTAKE) "" else "${schedule.times.size} par jour · "
    return "${count}prochain $day à ${formatHour(next.toLocalTime())}".replace("  ", " ").replaceFirstChar(Char::uppercase)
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
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(vessel.picture), null, Modifier.size(40.dp))
                Text(vessel.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Stepper(
                value = formatMl(quickAdd.amountOf(vessel)),
                unit = "",
                stepLabel = "${QuickAdd.STEP_ML} ml",
                onMinus = { update { it.withAmount(vessel, it.amountOf(vessel) - QuickAdd.STEP_ML) } },
                onPlus = { update { it.withAmount(vessel, it.amountOf(vessel) + QuickAdd.STEP_ML) } },
                compact = true,
            )
        }
    }
    Help("Ces quantités s’appliquent aux prochaines prises sur l’accueil et le widget.")
}

// ---------- Potichat et ambiance ----------

@Composable
private fun AmbianceEntry(title: String, subtitle: String, picture: Int, color: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth()
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        color = color,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(
            Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(painterResource(picture), null, Modifier.size(48.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Chevron()
        }
    }
}

@Composable
private fun AmbiancePage(
    state: SettingsUiState,
    update: ((Appearance) -> Appearance) -> Unit,
    setThresholds: (StageThresholds) -> Unit,
    updatePhrases: ((PhraseBook) -> PhraseBook) -> Unit,
) {
    val appearance = state.appearance
    var name by rememberSaveable { mutableStateOf(appearance.catName) }
    OutlinedTextField(
        value = name,
        onValueChange = { typed ->
            name = Appearance.limitName(typed)
            update { it.copy(catName = name) }
        },
        label = { Text("Nom du potichat") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.size(14.dp))
    CatPicker(appearance) { style -> update { it.copy(catStyle = style) } }
    Help("L’icône du téléphone change quand tu quittes l’appli.")
    var editing by rememberSaveable { mutableStateOf(false) }
    var seasonsOpen by rememberSaveable { mutableStateOf(false) }
    var phrasesOpen by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AmbianceEntry(
            "Fêtes et saisons", "Décors, chats et anniversaire",
            R.drawable.menu_seasons, MaterialTheme.colorScheme.tertiaryContainer,
        ) { seasonsOpen = true }
        AmbianceEntry(
            "Seuils des chats", "Place tes chats sur le bidon",
            R.drawable.menu_thresholds, MaterialTheme.colorScheme.primaryContainer,
        ) { editing = true }
        AmbianceEntry(
            "Phrases ${appearance.ofCat}", "Personnalise ses répliques",
            R.drawable.menu_phrases, MaterialTheme.colorScheme.secondaryContainer,
        ) { phrasesOpen = true }
    }
    if (seasonsOpen) {
        AmbienceDialog(appearance, update) { seasonsOpen = false }
    }
    if (phrasesOpen) {
        PhraseDialog(state.phrases, appearance, updatePhrases) { phrasesOpen = false }
    }
    if (editing) {
        StageThresholdDialog(
            state.today, appearance,
            onDismiss = { editing = false },
            onSave = {
                setThresholds(it)
                editing = false
            },
        )
    }
    SwitchRow("Bulles d'encouragement", "${appearance.name} commente chaque prise", appearance.encouragements) { value ->
        update { it.copy(encouragements = value) }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    val context = LocalContext.current
    SwitchRow("Vibration", "Active pour tester la vibration des prises", appearance.haptics) { value ->
        if (value) context.vibrateForIntake()
        update { it.copy(haptics = value) }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    SwitchRow("Animations", "${appearance.name} et la vague dans le bidon", appearance.animations) { value ->
        update { it.copy(animations = value) }
    }
    if (appearance.catStyle == CatStyle.PHOTO && appearance.animations) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SwitchRow(
            "Gestes photo",
            "Un geste au toucher ou après une prise. Désactive pour garder les mimiques.",
            appearance.photoGestures,
        ) { value -> update { it.copy(photoGestures = value) } }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    SwitchRow("Décor vivant", "Le vent, la mer, les guirlandes et quelques surprises", appearance.ambience.living) { value ->
        update { it.copy(ambience = it.ambience.copy(living = value)) }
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

private enum class WidgetPreview(val label: String, val width: Int, val height: Int) {
    ROW("2×1", 166, 68),
    COLUMN("1×2", 68, 166),
    SQUARE("2×2", 166, 166),
    WIDE("4×1", 342, 68),
}

@Composable
private fun WidgetPage(state: SettingsUiState, update: ((Appearance) -> Appearance) -> Unit) {
    val context = LocalContext.current
    var preview by rememberSaveable { mutableStateOf(WidgetPreview.ROW) }
    val scene = io.github.aurelbec.potiwotah.ui.LocalAmbiences.current.scenery
    val art = remember(state.today, state.appearance, preview, scene) {
        val layout = WidgetLayout(preview.width.toFloat(), preview.height.toFloat(), state.appearance.widgetButtons)
        widgetArt(context, state.today, state.appearance, layout, scene).asImageBitmap()
    }
    Text("Aperçu par format", Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.titleMedium)
    Segmented(WidgetPreview.entries, preview, WidgetPreview::label) { preview = it }
    Box(Modifier.fillMaxWidth().padding(vertical = 14.dp).heightIn(min = 166.dp), contentAlignment = Alignment.Center) {
        Image(art, "Widget ${preview.label}, ${state.today.percent} %", Modifier.size(preview.width.dp, preview.height.dp))
    }
    Label("Boutons actifs")
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Vessel.entries.forEach { vessel ->
            val active = vessel in state.appearance.widgetButtons
            val colors = MaterialTheme.colorScheme
            Surface(
                modifier = Modifier.weight(1f).toggleable(
                    value = active, role = Role.Checkbox, interactionSource = null, indication = null,
                ) {
                    update { current ->
                        val buttons = current.widgetButtons
                        current.copy(widgetButtons = if (vessel in buttons) buttons - vessel else buttons + vessel)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = if (active) colors.secondaryContainer else colors.surfaceContainerLow,
                border = choiceBorder(active),
            ) {
                Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(vessel.picture), null, Modifier.size(36.dp), alpha = if (active) 1f else .45f)
                    SingleLineValue(vessel.label, MaterialTheme.typography.labelLarge)
                    SingleLineValue(
                        (if (active) "✓ " else "") + formatMl(state.quickAdd.amountOf(vessel)),
                        MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
    if (state.appearance.widgetButtons.isEmpty()) Help("Sans bouton, tout le widget ouvre l’appli.")
    SwitchRow("Afficher ${state.appearance.name}", "Il change de stade en direct", state.appearance.widgetShowsCat) { value ->
        update { it.copy(widgetShowsCat = value) }
    }
    Help(
        "Sur ton écran d’accueil, fais un appui long, puis choisis Widgets et Potiwotah. " +
            "Redimensionne le widget pour changer de format. Touche le pourcentage pour ouvrir l’appli " +
            "ou un contenant pour ajouter une prise. Les quantités se règlent dans Ajout rapide.",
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
private fun AboutPage(update: String?, downloadPage: String) {
    val browser = LocalUriHandler.current
    var unavailable by remember { mutableStateOf(false) }
    Text("Potiwotah", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
    Text("Version ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}")
    Button(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        onClick = {
            try {
                browser.openUri(downloadPage)
                unavailable = false
            } catch (_: IllegalArgumentException) {
                unavailable = true
            }
        },
    ) {
        if (update != null) UpdateBadge(Modifier.padding(end = 8.dp))
        Text(
            update?.let { "Mettre à jour vers la $it" } ?: "Télécharger la dernière version",
            textAlign = TextAlign.Center,
        )
    }
    if (unavailable) {
        androidx.compose.foundation.text.selection.SelectionContainer {
            Text("Ouvre ce lien dans ton navigateur\n$downloadPage")
        }
    }
    Help("Sur la page de Potiwotah, touche le bouton de téléchargement puis ouvre le fichier APK. Aucun compte nécessaire.")
    Help(
        if (BuildConfig.DEBUG) "La version stable s’installe à côté de Potiwotah test avec son propre historique."
        else "Installe la mise à jour sans désinstaller Potiwotah pour garder ton historique.",
    )
}

// ---------- Briques des pages ----------

@Composable
internal fun SwitchRow(label: String, description: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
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
        Chevron()
    }
}

@Composable
private fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val active = option == selected
            Surface(
                modifier = Modifier.selectable(active, role = Role.RadioButton, interactionSource = null, indication = null) { onSelect(option) },
                shape = RoundedCornerShape(16.dp),
                color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = choiceBorder(active),
            ) {
                Text(label(option), Modifier.padding(12.dp), style = MaterialTheme.typography.labelLarge)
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
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium
            SingleLineValue(value, style.copy(color = contentColor))
            if (unit.isNotEmpty()) Text(unit, color = contentColor.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
        }
        StepButton("+", "Plus $stepLabel", onPlus, buttonColor, contentColor, compact)
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit, color: Color, contentColor: Color, compact: Boolean) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier
            .size(if (compact) 48.dp else 56.dp)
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
private fun CatPicker(appearance: Appearance, onChange: (CatStyle) -> Unit) {
    val selected = appearance.catStyle
    Text("Style ${appearance.ofCat}", Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.titleMedium)
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CatStyle.entries.forEach { option ->
            val active = selected == option
            val portrait = when (option) {
                CatStyle.PHOTO -> R.drawable.portrait_photo
                CatStyle.GINGER -> R.drawable.portrait_cartoon
                CatStyle.GRAY_TABBY -> R.drawable.portrait_gray
                CatStyle.TUXEDO -> R.drawable.portrait_tux
            }
            Surface(
                modifier = Modifier.weight(1f).selectable(
                    selected = active, role = Role.RadioButton, interactionSource = null, indication = null,
                ) { onChange(option) },
                shape = RoundedCornerShape(16.dp),
                color = if (active) colors.secondaryContainer else colors.surfaceContainerLow,
                border = choiceBorder(active),
            ) {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(portrait), null, Modifier.fillMaxWidth().aspectRatio(1f))
                    SingleLineValue(option.label, MaterialTheme.typography.titleSmall, Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun choiceBorder(active: Boolean): BorderStroke {
    val colors = MaterialTheme.colorScheme
    val outline = when {
        !active -> colors.outlineVariant
        colors.background.luminance() < .5f -> colors.secondary
        else -> colors.onSurface
    }
    return BorderStroke(2.dp, outline)
}
