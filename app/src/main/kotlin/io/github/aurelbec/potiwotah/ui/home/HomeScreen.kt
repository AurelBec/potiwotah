package io.github.aurelbec.potiwotah.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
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
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.Encouragements
import io.github.aurelbec.potiwotah.domain.HydrationStats
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import io.github.aurelbec.potiwotah.ui.AnimatedCat
import io.github.aurelbec.potiwotah.ui.SingleLineValue
import io.github.aurelbec.potiwotah.ui.formatLongDate
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import io.github.aurelbec.potiwotah.ui.picture
import io.github.aurelbec.potiwotah.ui.theme.DisplayFont
import io.github.aurelbec.potiwotah.ui.theme.Ink
import io.github.aurelbec.potiwotah.ui.theme.isDark
import io.github.aurelbec.potiwotah.ui.theme.skyColor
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
    val dark = isDark(state.appearance.theme)
    val sky = skyColor(dark)
    var reaction by remember { mutableIntStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sceneHeight = (maxHeight - 305.dp).coerceIn(280.dp, 510.dp)
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.fillMaxWidth().background(sky).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.icon_drop), null, Modifier.size(32.dp))
                SingleLineValue("Potiwotah", MaterialTheme.typography.headlineMedium, Modifier.weight(1f))
                if (state.streakDays > 0) {
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(painterResource(R.drawable.icon_flame), "Série en cours", Modifier.size(22.dp))
                            Text(" ${state.streakDays} j", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().background(sky)) {
                Image(
                    painterResource(if (dark) R.drawable.sea_night else R.drawable.sea),
                    null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds,
                )
                Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                    if (state.appearance.encouragements) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(0.86f).rotate(-2f),
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White, contentColor = Ink, border = BorderStroke(2.dp, Ink),
                        ) {
                            Text(
                                bubble ?: Encouragements.greeting(today.stage),
                                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
                                fontSize = 15.sp, lineHeight = 19.sp,
                            )
                        }
                    }
                    val space = if (state.appearance.encouragements) 60.dp else 0.dp
                    Row(
                        Modifier.fillMaxWidth().height(sceneHeight - space)
                            .padding(top = 8.dp, bottom = 22.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        AnimatedCat(
                            today.stage, state.appearance.catStyle, state.appearance.animations,
                            reaction, Modifier.weight(1.7f).fillMaxHeight(),
                        )
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                            Bidon(today.totalMl, today.goalMl, state.appearance.animations,
                                Modifier.fillMaxWidth(0.75f).fillMaxHeight(0.78f).rotate(6f))
                        }
                    }
                }
            }
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 43.sp, fontWeight = FontWeight.Bold)) { append(formatNumber(today.totalMl)) }
                    append(" / ${formatMl(today.goalMl)}")
                },
                fontFamily = DisplayFont, fontSize = 22.sp, lineHeight = 48.sp,
            )
            Text(
                if (today.goalReached) "Objectif atteint, mission accomplie !" else "Encore ${formatMl(today.goalMl - today.totalMl)} pour aujourd’hui",
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Vessel.entries.forEach { vessel ->
                    VesselButton(vessel, state.quickAdd.amountOf(vessel), {
                        reaction++
                        onAdd(vessel)
                    }, Modifier.weight(1f))
                }
            }
            TextButton(onClick = onUndo, enabled = today.totalMl > 0) {
                Icon(painterResource(R.drawable.icon_undo), null)
                Text("Annuler la dernière prise", Modifier.padding(start = 6.dp), fontWeight = FontWeight.ExtraBold)
            }
            Text(formatLongDate(today.day), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun VesselButton(vessel: Vessel, amountMl: Int, onClick: () -> Unit, modifier: Modifier) {
    val tint = when (vessel) {
        Vessel.SMALL_GLASS -> Color(0xFFAAEDDC)
        Vessel.CUP -> Color(0xFFFFE38D)
        Vessel.FLASK -> Color(0xFFFFB29F)
    }
    Surface(
        onClick = onClick, modifier = modifier, shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.dp, Ink), color = tint, contentColor = Ink, shadowElevation = 3.dp,
    ) {
        Column(Modifier.padding(vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(vessel.picture), null, Modifier.size(46.dp))
            SingleLineValue(vessel.label, MaterialTheme.typography.labelLarge)
            SingleLineValue("+ ${formatMl(amountMl)}", MaterialTheme.typography.titleMedium)
        }
    }
}
