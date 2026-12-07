package io.github.aurelbec.potiwotah.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.debug.DebugTools
import io.github.aurelbec.potiwotah.domain.GoalHistory
import io.github.aurelbec.potiwotah.domain.ReminderMode
import io.github.aurelbec.potiwotah.domain.ReminderSchedule
import io.github.aurelbec.potiwotah.reminders.Reminders
import io.github.aurelbec.potiwotah.ui.debug.DebugSection
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val hydration: HydrationRepository,
    private val reminders: Reminders,
) : ViewModel() {
    val goalMl: StateFlow<Int?> = hydration.observeGoal()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val schedule: StateFlow<ReminderSchedule?> = reminders.schedule
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun changeGoal(deltaMl: Int) {
        val current = goalMl.value ?: return
        viewModelScope.launch { hydration.setGoal(current + deltaMl) }
    }

    fun setRemindersEnabled(enabled: Boolean) = updateSchedule { it.copy(enabled = enabled) }

    fun setMode(mode: ReminderMode) = updateSchedule { it.copy(mode = mode) }

    fun addCustomTime(time: LocalTime) =
        updateSchedule { it.copy(customTimes = (it.customTimes + time).distinct().sorted()) }

    fun removeCustomTime(time: LocalTime) = updateSchedule { it.copy(customTimes = it.customTimes - time) }

    private fun updateSchedule(transform: (ReminderSchedule) -> ReminderSchedule) {
        viewModelScope.launch { reminders.updateSchedule(transform) }
    }
}

private val HourFormat = DateTimeFormatter.ofPattern("HH'h'mm")

/** [debugTools] n'est fourni que dans les builds debug. */
@Composable
fun SettingsScreen(viewModel: SettingsViewModel, debugTools: DebugTools? = null) {
    val goal by viewModel.goalMl.collectAsStateWithLifecycle()
    val schedule by viewModel.schedule.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Objectif quotidien", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            FilledTonalButton(onClick = { viewModel.changeGoal(-GoalHistory.STEP_ML) }) { Text("−") }
            Text(goal?.let { "$it ml" } ?: "…", style = MaterialTheme.typography.headlineSmall)
            FilledTonalButton(onClick = { viewModel.changeGoal(GoalHistory.STEP_ML) }) { Text("+") }
        }

        HorizontalDivider()

        schedule?.let { RemindersSection(it, viewModel) }

        debugTools?.let {
            HorizontalDivider()
            DebugSection(it)
        }
    }
}

@Composable
private fun RemindersSection(current: ReminderSchedule, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    // Si la permission est refusée, le programme reste enregistré : les rappels sont juste muets.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Rappels « Bois de l'eau »", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = current.enabled,
                onCheckedChange = { enabled ->
                    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    if (enabled && needsPermission) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    viewModel.setRemindersEnabled(enabled)
                },
            )
        }
        if (current.enabled) {
            ModeOption(
                label = "Par défaut : " + ReminderSchedule.DEFAULT_TIMES.joinToString { "${it.hour}h" },
                selected = current.mode == ReminderMode.DEFAULT,
                onClick = { viewModel.setMode(ReminderMode.DEFAULT) },
            )
            ModeOption(
                label = "Personnalisé",
                selected = current.mode == ReminderMode.CUSTOM,
                onClick = { viewModel.setMode(ReminderMode.CUSTOM) },
            )
            if (current.mode == ReminderMode.CUSTOM) {
                CustomTimes(
                    times = current.customTimes,
                    onAdd = viewModel::addCustomTime,
                    onRemove = viewModel::removeCustomTime,
                )
            }
        }
    }
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = 8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomTimes(times: List<LocalTime>, onAdd: (LocalTime) -> Unit, onRemove: (LocalTime) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    times.forEach { time ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(time.format(HourFormat), Modifier.weight(1f))
            TextButton(onClick = { onRemove(time) }) { Text("Supprimer") }
        }
    }
    OutlinedButton(onClick = { picking = true }) { Text("Ajouter un horaire") }
    if (picking) {
        val state = rememberTimePickerState(initialHour = 10, initialMinute = 30, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    onAdd(LocalTime.of(state.hour, state.minute))
                    picking = false
                }) { Text("Ajouter") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Annuler") } },
            text = { TimePicker(state = state) },
        )
    }
}
