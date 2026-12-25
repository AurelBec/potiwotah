package io.github.aurelbec.potiwotah.ui.settings

import androidx.compose.runtime.Composable
import io.github.aurelbec.potiwotah.domain.Ambience
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.aurelbec.potiwotah.domain.Celebration
import io.github.aurelbec.potiwotah.domain.Season

// Seul le bandeau change. Les essais ne touchent ni l’horloge ni les préférences.
@Composable
internal fun ScenePreview(current: Ambience, animate: Boolean) {
    var sample by rememberSaveable { mutableIntStateOf(0) }
    val previews = remember(current) {
        listOf(
            "En direct" to null,
            "Hiver" to Ambience(Season.WINTER, 480, null),
            "Printemps" to Ambience(Season.SPRING, 720, null),
            "Été" to Ambience(Season.SUMMER, 1260, null),
            "Automne" to Ambience(Season.AUTUMN, 1320, null),
            "Noël" to Ambience(Season.WINTER, 1140, Celebration.CHRISTMAS),
            "Nouvel An" to Ambience(Season.WINTER, 0, Celebration.NEW_YEAR),
            "Saint-Valentin" to Ambience(Season.WINTER, 960, Celebration.VALENTINE),
            "Pâques" to Ambience(Season.SPRING, 660, Celebration.EASTER),
            "14 juillet" to Ambience(Season.SUMMER, 1360, Celebration.BASTILLE_DAY),
            "Halloween" to Ambience(Season.AUTUMN, 1200, Celebration.HALLOWEEN),
            "Anniversaire" to current.copy(celebration = Celebration.BIRTHDAY),
        )
    }
    SceneBanner(previews[sample].second ?: current, animate)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Aperçu", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        ChoiceMenu(previews[sample].first, previews.map { it.first }) { sample = it }
    }
}
