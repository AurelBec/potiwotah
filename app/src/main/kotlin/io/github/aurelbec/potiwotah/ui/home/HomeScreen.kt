package io.github.aurelbec.potiwotah.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.Moment
import io.github.aurelbec.potiwotah.domain.PhraseBook
import io.github.aurelbec.potiwotah.domain.HydrationStats
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.Vessel
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import io.github.aurelbec.potiwotah.ui.AnimatedCat
import io.github.aurelbec.potiwotah.ui.SingleLineValue
import io.github.aurelbec.potiwotah.ui.formatMl
import io.github.aurelbec.potiwotah.ui.formatNumber
import io.github.aurelbec.potiwotah.ui.picture
import io.github.aurelbec.potiwotah.ui.theme.Ink
import io.github.aurelbec.potiwotah.ui.theme.isDark
import io.github.aurelbec.potiwotah.ui.theme.skyColor
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val today: DayProgress,
    val streakDays: Int,
    val quickAdd: QuickAdd,
    val appearance: Appearance,
    val phrases: PhraseBook,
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
        preferences.phrases,
    ) { today, days, quickAdd, appearance, phrases ->
        HomeUiState(today, HydrationStats.of(days, today.day).streakDays, quickAdd, appearance, phrases)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Une réaction ne vaut que pour la progression qui l'a déclenchée.
    private val reaction = MutableStateFlow<Pair<DayProgress, Moment>?>(null)
    val bubble: StateFlow<Moment?> = combine(state, reaction) { current, message ->
        message?.takeIf { it.first == current?.today }?.second
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun add(vessel: Vessel, amountMl: Int) {
        viewModelScope.launch {
            val progress = repository.addIntake(amountMl, vessel)
            reaction.value = progress to Moment.INTAKE
        }
    }

    fun undo() {
        viewModelScope.launch {
            reaction.value = repository.undoLastIntake() to Moment.UNDO
        }
    }

    private companion object {
        const val STREAK_WINDOW_DAYS = 365L
    }
}

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val moment by viewModel.bubble.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current
    val current = state ?: return
    val bubble = remember(current.today, current.phrases, moment) {
        val stage = current.today.stage
        current.phrases.choices(moment ?: Moment.HOME, stage).randomOrNull()
            ?: current.phrases.choices(Moment.HOME, stage).randomOrNull()
    }
    var reaction by remember { mutableIntStateOf(0) }
    val add: (Vessel) -> Unit = { vessel ->
        if (current.appearance.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        reaction++
        viewModel.add(vessel, current.quickAdd.amountOf(vessel))
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Le décor s’adapte à la place laissée par les commandes et la taille de police.
        val compact = maxHeight < 550.dp || LocalDensity.current.fontScale > 1.3f
        if (maxWidth > maxHeight && maxWidth >= 540.dp) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    HomeHeader(current)
                    HomeScene(current, bubble, reaction, Modifier.weight(1f))
                }
                Controls(current, add, viewModel::undo, compact = true, modifier = Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                HomeHeader(current)
                HomeScene(current, bubble, reaction, Modifier.weight(1f))
                Controls(current, add, viewModel::undo, compact, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun HomeHeader(state: HomeUiState) {
    val sky = skyColor(isDark(state.appearance.theme))
    val titleHeight = with(LocalDensity.current) { 36.sp.toDp().coerceAtLeast(34.dp) }
    Row(
        Modifier.fillMaxWidth().background(sky).padding(horizontal = 16.dp, vertical = 10.dp).height(titleHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.icon_drop), null, Modifier.size(32.dp))
        SingleLineValue("Potiwotah", MaterialTheme.typography.headlineMedium.copy(color = MaterialTheme.colorScheme.onBackground), Modifier.weight(1f))
        if (state.streakDays > 0) {
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiaryContainer) {
                Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.icon_flame), "Série en cours", Modifier.size(22.dp))
                    SingleLineValue(" ${state.streakDays} j", MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun HomeScene(state: HomeUiState, bubble: String?, reaction: Int, modifier: Modifier) {
    val dark = isDark(state.appearance.theme)
    val today = state.today
    Box(modifier.fillMaxWidth().background(skyColor(dark))) {
        Image(
            painterResource(if (dark) R.drawable.sea_night else R.drawable.sea),
            null, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds,
        )
        if (dark) {
            // Sans bulle, le bouchon remonte dans le ciel.
            val moonArea = if (state.appearance.encouragements) .34f else .19f
            Image(
                painterResource(R.drawable.moon), null,
                Modifier.align(Alignment.TopEnd).padding(end = 6.dp).fillMaxWidth(.15f).fillMaxHeight(moonArea),
            )
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            if (state.appearance.encouragements) {
                // La réplique peut changer à chaque prise. Sa longueur ne doit pas redimensionner le bidon.
                val bubbleHeight = with(LocalDensity.current) { 40.sp.toDp() + 18.dp }
                Surface(
                    modifier = Modifier.fillMaxWidth(0.86f).height(bubbleHeight).rotate(-2f),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White, contentColor = Ink, border = BorderStroke(2.dp, Ink),
                ) {
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                        BasicText(
                            text = bubble ?: "${formatMl(today.totalMl)} / ${formatMl(today.goalMl)}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textAlign = TextAlign.Center, fontWeight = FontWeight.Bold,
                                lineHeight = 1.22.em, color = Ink,
                            ),
                            maxLines = 3,
                            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 15.sp),
                        )
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().weight(1f)
                    .padding(top = 8.dp, bottom = 18.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                AnimatedCat(
                    today.stage, state.appearance,
                    reaction, Modifier.weight(1.7f).fillMaxHeight(),
                )
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                    Bidon(today.totalMl, today.goalMl, state.appearance.animations,
                        Modifier.fillMaxWidth(0.75f).fillMaxHeight(0.78f).rotate(6f))
                }
            }
        }
    }
}

@Composable
private fun Controls(
    state: HomeUiState,
    onAdd: (Vessel) -> Unit,
    onUndo: () -> Unit,
    compact: Boolean,
    modifier: Modifier,
) {
    val today = state.today
    val totalHeight = with(LocalDensity.current) { (if (compact) 38.sp else 50.sp).toDp() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(totalHeight).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            BasicText(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = if (compact) 1.6.em else 1.95.em, fontWeight = FontWeight.Bold)) {
                        append(formatNumber(today.totalMl))
                    }
                    append(" / ${formatMl(today.goalMl)}")
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground, lineHeight = if (compact) 1.9.em else 2.2.em,
                ),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = if (compact) 19.sp else 22.sp),
            )
        }
        Box(
            Modifier.height(with(LocalDensity.current) { 22.sp.toDp() }).padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            SingleLineValue(
                if (today.goalReached) "Objectif atteint, mission accomplie !" else "Encore ${formatMl(today.goalMl - today.totalMl)} pour aujourd’hui",
                MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (compact) 3.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Vessel.entries.forEach { vessel ->
                VesselButton(vessel, state.quickAdd.amountOf(vessel), { onAdd(vessel) }, Modifier.weight(1f), compact)
            }
        }
        TextButton(onClick = onUndo, enabled = today.totalMl > 0) {
            Icon(painterResource(R.drawable.icon_undo), null)
            Text("Annuler la dernière prise", Modifier.padding(start = 6.dp), fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun VesselButton(vessel: Vessel, amountMl: Int, onClick: () -> Unit, modifier: Modifier, compact: Boolean) {
    val tint = when (vessel) {
        Vessel.SMALL_GLASS -> Color(0xFFAAEDDC)
        Vessel.CUP -> Color(0xFFFFE38D)
        Vessel.FLASK -> Color(0xFFFFB29F)
    }
    Surface(
        onClick = onClick, modifier = modifier, shape = RoundedCornerShape(18.dp),
        border = BorderStroke(2.dp, Ink), color = tint, contentColor = Ink, shadowElevation = 3.dp,
    ) {
        Column(Modifier.padding(vertical = if (compact) 3.dp else 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(painterResource(vessel.picture), null, Modifier.size(if (compact) 30.dp else 46.dp))
            SingleLineValue(vessel.label, MaterialTheme.typography.labelLarge)
            SingleLineValue("+ ${formatMl(amountMl)}", MaterialTheme.typography.titleMedium)
        }
    }
}
