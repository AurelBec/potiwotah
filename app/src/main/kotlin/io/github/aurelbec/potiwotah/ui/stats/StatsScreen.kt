package io.github.aurelbec.potiwotah.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.HydrationStats
import java.time.Clock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class StatsUiState(val stats: HydrationStats, val recentDays: List<DayProgress>)

class StatsViewModel(repository: HydrationRepository, clock: Clock) : ViewModel() {
    private val today = LocalDate.now(clock)

    // Une année entière pour que la série ne soit pas tronquée ; l'historique affiché se limite au mois.
    val state: StateFlow<StatsUiState?> = repository
        .observeDays(from = today.minusDays(HISTORY_DAYS - 1), to = today)
        .map { days ->
            StatsUiState(
                stats = HydrationStats.of(days, today),
                recentDays = days.dropWhile { it.totalMl == 0 }.takeLast(RECENT_DAYS).reversed(),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private companion object {
        const val HISTORY_DAYS = 365L
        const val RECENT_DAYS = 30
    }
}

@Composable
fun StatsScreen(viewModel: StatsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    state?.let { StatsContent(it) }
}

private val DayFormat = DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH)

@Composable
private fun StatsContent(state: StatsUiState) {
    LazyColumn(
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Kpi("Moyenne", "${state.stats.averageMl} ml", Modifier.weight(1f))
                Kpi("Réussite", "${state.stats.successRatePercent} %", Modifier.weight(1f))
                Kpi("Série", "${state.stats.streakDays} j", Modifier.weight(1f))
            }
        }
        item { Text("Historique", style = MaterialTheme.typography.titleMedium) }
        if (state.recentDays.isEmpty()) {
            item { Text("Pas encore de prise : le potichat attend son premier verre !") }
        }
        items(state.recentDays, key = { it.day.toString() }) { day -> DayRow(day) }
    }
}

@Composable
private fun Kpi(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DayRow(day: DayProgress) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(day.stage.emoji, style = MaterialTheme.typography.titleLarge)
        Column(Modifier.weight(1f)) {
            Text(day.day.format(DayFormat), style = MaterialTheme.typography.bodyLarge)
            Text(day.stage.label, style = MaterialTheme.typography.bodySmall)
        }
        Text("${day.totalMl} / ${day.goalMl} ml", style = MaterialTheme.typography.bodyMedium)
    }
}
