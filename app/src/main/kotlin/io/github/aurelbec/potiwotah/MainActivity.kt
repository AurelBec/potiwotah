package io.github.aurelbec.potiwotah

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.ui.home.HomeScreen
import io.github.aurelbec.potiwotah.ui.home.HomeViewModel
import io.github.aurelbec.potiwotah.ui.settings.SettingsScreen
import io.github.aurelbec.potiwotah.ui.settings.SettingsViewModel
import io.github.aurelbec.potiwotah.ui.stats.StatsScreen
import io.github.aurelbec.potiwotah.ui.stats.StatsViewModel
import io.github.aurelbec.potiwotah.ui.theme.PotiwotahTheme
import io.github.aurelbec.potiwotah.ui.theme.isDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = appContainer()
        setContent {
            val appearance by container.preferences.appearance.collectAsStateWithLifecycle(initialValue = Appearance())
            val dark = isDark(appearance.theme)
            // Le thème choisi dans les réglages peut différer de celui du téléphone : les icônes des
            // barres système suivent celui de l'app.
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
            }
            PotiwotahTheme(appearance.theme) { PotiwotahRoot(container) }
        }
    }
}

private enum class Tab(val emoji: String, val label: String) {
    HOME("💧", "Accueil"),
    STATS("📊", "Stats"),
    SETTINGS("⚙️", "Réglages"),
}

@Composable
private fun PotiwotahRoot(container: AppContainer) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Text(item.emoji, fontSize = 22.sp) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    viewModel { HomeViewModel(container.hydrationRepository, container.preferences, container.clock) },
                )
                Tab.STATS -> StatsScreen(viewModel { StatsViewModel(container.hydrationRepository, container.clock) })
                Tab.SETTINGS -> SettingsScreen(
                    viewModel {
                        SettingsViewModel(
                            container.hydrationRepository,
                            container.reminders,
                            container.preferences,
                            container.historyExporter,
                        )
                    },
                    debugTools = container.debugTools.takeIf { BuildConfig.DEBUG },
                )
            }
        }
    }
}
