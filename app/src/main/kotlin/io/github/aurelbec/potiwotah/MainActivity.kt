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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.aurelbec.potiwotah.ui.LocalAmbiences
import io.github.aurelbec.potiwotah.ui.rememberAmbiences
import io.github.aurelbec.potiwotah.ui.landscape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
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
import io.github.aurelbec.potiwotah.ui.theme.skyColor

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = appContainer()
        setContent {
            val appearance by container.preferences.appearance.collectAsStateWithLifecycle(initialValue = Appearance())
            val dark = isDark(appearance.theme)
            var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
            val ambiences = rememberAmbiences(container.clock, appearance.ambience)
            val statusDark = if (tab == Tab.HOME) ambiences.scenery?.landscape()?.lightText ?: dark else dark
            // Le thème choisi dans les réglages peut différer de celui du téléphone : les icônes des
            // barres système suivent celui de l'app.
            LaunchedEffect(dark, statusDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { statusDark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                )
            }
            CompositionLocalProvider(LocalAmbiences provides ambiences) {
                PotiwotahTheme(appearance.theme) { PotiwotahRoot(container, appearance, tab) { tab = it } }
            }
        }
    }
}

private enum class Tab(val icon: Int, val label: String) {
    HOME(R.drawable.icon_cat, "Accueil"),
    STATS(R.drawable.icon_chart, "Stats"),
    SETTINGS(R.drawable.icon_settings, "Réglages"),
}

@Composable
private fun PotiwotahRoot(container: AppContainer, appearance: Appearance, tab: Tab, select: (Tab) -> Unit) {
    val sky = LocalAmbiences.current.scenery?.landscape()?.let { androidx.compose.ui.graphics.Color(it.sky) }
        ?: skyColor(isDark(appearance.theme))
    Scaffold(
        containerColor = if (tab == Tab.HOME) sky else MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { select(item) },
                        icon = { Icon(painterResource(item.icon), null, Modifier.size(26.dp)) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    viewModel { HomeViewModel(container.hydrationRepository, container.preferences) },
                )
                Tab.STATS -> StatsScreen(viewModel { StatsViewModel(container.hydrationRepository, container.clock) }, appearance)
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
