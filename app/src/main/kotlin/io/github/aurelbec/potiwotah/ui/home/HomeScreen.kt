package io.github.aurelbec.potiwotah.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.Encouragements
import io.github.aurelbec.potiwotah.domain.HydrationStats
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import io.github.aurelbec.potiwotah.ui.EmojiBadge
import io.github.aurelbec.potiwotah.ui.formatLongDate
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val today: DayProgress,
    val streakDays: Int,
    val quickAdd: QuickAdd,
    val appearance: Appearance,
)

class HomeViewModel(
    private val repository: HydrationRepository,
    preferences: UserPreferences,
    clock: Clock,
) : ViewModel() {
    private val launchDay = LocalDate.now(clock)

    val state: StateFlow<HomeUiState?> = combine(
        repository.observeToday(),
        // Une année pour que la série ne soit pas tronquée.
        repository.observeDays(launchDay.minusDays(STREAK_WINDOW_DAYS), launchDay),
        preferences.quickAdd,
        preferences.appearance,
    ) { today, days, quickAdd, appearance ->
        HomeUiState(today, HydrationStats.of(days, today.day).streakDays, quickAdd, appearance)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _bubble = MutableStateFlow<String?>(null)
    val bubble: StateFlow<String?> = _bubble.asStateFlow()

    fun add(vessel: Vessel, amountMl: Int) {
        viewModelScope.launch {
            val progress = repository.addIntake(amountMl, vessel)
            _bubble.value = Encouragements.after(progress.stage)
        }
    }

    fun undo() {
        viewModelScope.launch {
            repository.undoLastIntake()
            _bubble.value = "Oups, c'est annulé ! 🙀"
        }
    }

    private companion object {
        const val STREAK_WINDOW_DAYS = 365L
    }
}

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val bubble by viewModel.bubble.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    Box(Modifier.fillMaxSize()) {
        state?.let { current ->
            HomeContent(
                state = current,
                bubble = bubble,
                onAdd = { vessel ->
                    val amountMl = current.quickAdd.amountOf(vessel)
                    if (current.appearance.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.add(vessel, amountMl)
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val result = snackbar.showSnackbar(
                            message = "${vessel.label} +${formatMl(amountMl)}",
                            actionLabel = "Annuler",
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) viewModel.undo()
                    }
                },
                onUndo = {
                    snackbar.currentSnackbarData?.dismiss()
                    viewModel.undo()
                },
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(12.dp))
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    bubble: String?,
    onAdd: (Vessel) -> Unit,
    onUndo: () -> Unit,
) {
    val today = state.today
    val stage = today.stage
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatLongDate(today.day),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.weight(1f))
            StreakChip(state.streakDays)
        }
        if (state.appearance.encouragements) SpeechBubble(bubble ?: "Miaou ! On commence ?")
        // Placeholder : les illustrations du potichat remplaceront l'emoji (docs/ARCHITECTURE.md).
        EmojiBadge(stage.emoji, 88.dp)
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) { append(stage.label) }
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(" · ${today.percent} %") }
            },
            style = MaterialTheme.typography.titleSmall,
        )
        Bidon(totalMl = today.totalMl, goalMl = today.goalMl, animated = state.appearance.animations)
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)) {
                    append(formatNumber(today.totalMl))
                }
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                    append(" / ${formatMl(today.goalMl)}")
                }
            },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            if (today.goalReached) "Objectif atteint, bravo !" else "Encore ${formatMl(today.goalMl - today.totalMl)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Vessel.entries.forEach { vessel ->
                VesselButton(
                    vessel = vessel,
                    amountMl = state.quickAdd.amountOf(vessel),
                    onClick = { onAdd(vessel) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        TextButton(onClick = onUndo, enabled = today.totalMl > 0) {
            Text("↶ Annuler la dernière prise", fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun StreakChip(streakDays: Int) {
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer) {
        Text(
            text = when (streakDays) {
                0 -> "Pas encore de série"
                1 -> "🔥 Série de 1 jour"
                else -> "🔥 Série de $streakDays jours"
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun SpeechBubble(text: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Crossfade(targetState = text, label = "bubble") { message ->
            Text(
                text = message,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun VesselButton(vessel: Vessel, amountMl: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(vessel.emoji, fontSize = 26.sp)
            Text(vessel.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            Text("+${formatNumber(amountMl)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        }
    }
}
