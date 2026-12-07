package io.github.aurelbec.potiwotah.ui.home

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.Encouragements
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.Vessel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: HydrationRepository) : ViewModel() {
    val today: StateFlow<DayProgress?> = repository.observeToday()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _bubble = MutableStateFlow<String?>(null)
    val bubble: StateFlow<String?> = _bubble.asStateFlow()

    fun add(vessel: Vessel) {
        viewModelScope.launch {
            val progress = repository.addIntake(vessel.amountMl)
            _bubble.value = Encouragements.after(progress.stage)
        }
    }

    fun undo() {
        viewModelScope.launch {
            repository.undoLastIntake()
            _bubble.value = "Oups, c'est annulé ! 🙀"
        }
    }
}

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val today by viewModel.today.collectAsStateWithLifecycle()
    val bubble by viewModel.bubble.collectAsStateWithLifecycle()
    HomeContent(today = today, bubble = bubble, onAdd = viewModel::add, onUndo = viewModel::undo)
}

@Composable
private fun HomeContent(
    today: DayProgress?,
    bubble: String?,
    onAdd: (Vessel) -> Unit,
    onUndo: () -> Unit,
) {
    val stage = today?.stage ?: MascotStage.CACTUS
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SpeechBubble(bubble ?: "Miaou ! On commence ?")
        // Placeholder : les illustrations du potichat remplaceront l'emoji (docs/ARCHITECTURE.md).
        Text(stage.emoji, fontSize = 72.sp)
        Text(stage.label, style = MaterialTheme.typography.titleMedium)
        Bidon(fillFraction = today?.fraction ?: 0f)
        Text(
            text = today?.let { "${it.totalMl} ml / ${it.goalMl} ml" } ?: "…",
            style = MaterialTheme.typography.headlineSmall,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Vessel.entries.forEach { vessel ->
                VesselButton(vessel, onClick = { onAdd(vessel) }, modifier = Modifier.weight(1f))
            }
        }
        TextButton(onClick = onUndo, enabled = (today?.totalMl ?: 0) > 0) {
            Text("Annuler la dernière prise")
        }
    }
}

@Composable
private fun SpeechBubble(text: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        tonalElevation = 2.dp,
    ) {
        Crossfade(targetState = text, label = "bubble") { message ->
            Text(
                text = message,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun VesselButton(vessel: Vessel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(vessel.emoji, fontSize = 28.sp)
            Text(vessel.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            Text("+${vessel.amountMl} ml", style = MaterialTheme.typography.labelSmall)
        }
    }
}
