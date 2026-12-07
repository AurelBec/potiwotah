package io.github.aurelbec.potiwotah.ui.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.aurelbec.potiwotah.debug.DebugTools
import kotlinx.coroutines.launch

/** Le menu debug, en bas de l'onglet Objectifs des builds debug. */
@Composable
fun DebugSection(tools: DebugTools) {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    fun launchAction(action: suspend () -> String) {
        scope.launch { status = action() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("🛠 Outils de test (build debug)", style = MaterialTheme.typography.titleMedium)
        DebugButton("Remplir les 14 derniers jours") {
            launchAction { "✓ ${tools.seedHistory()} journées de démo écrites : va voir les stats" }
        }
        DebugButton("Vider la journée") {
            launchAction {
                tools.clearToday()
                "✓ Journée vidée"
            }
        }
        DebugButton("Envoyer un rappel maintenant") {
            launchAction {
                if (tools.sendReminderNow()) "✓ Rappel envoyé"
                else "✗ Permission de notification manquante : active les rappels plus haut"
            }
        }
        DebugButton("Rappel via l'alarme dans 1 min") {
            launchAction {
                tools.scheduleReminderInOneMinute()
                "✓ Alarme dans ~1 min : verrouille le téléphone et attends"
            }
        }
        status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun DebugButton(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(label) }
}
