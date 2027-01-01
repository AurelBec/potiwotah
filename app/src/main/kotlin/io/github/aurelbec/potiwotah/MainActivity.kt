package io.github.aurelbec.potiwotah

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.aurelbec.potiwotah.ui.LocalAmbiences
import io.github.aurelbec.potiwotah.ui.Sea
import io.github.aurelbec.potiwotah.ui.UpdateBadge
import io.github.aurelbec.potiwotah.ui.rememberAmbiences
import io.github.aurelbec.potiwotah.ui.rememberTide
import io.github.aurelbec.potiwotah.ui.landscape
import io.github.aurelbec.potiwotah.ui.tabs
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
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
import io.github.aurelbec.potiwotah.ui.theme.inkOn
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
            val landscape = ambiences.scenery?.landscape()
            val statusDark = landscape?.lightText?.takeIf { tab == Tab.HOME } ?: dark
            // La mer descend sous les boutons d'Android, sur les trois onglets.
            val navigationDark = landscape?.let { inkOn(Color(it.sea)) == Color.White } ?: dark
            // Le thème choisi dans les réglages peut différer de celui du téléphone : les icônes des
            // barres système suivent celui de l'app.
            LaunchedEffect(navigationDark, statusDark) {
                val clear = Color.Transparent.toArgb()
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(clear, clear) { statusDark },
                    navigationBarStyle = SystemBarStyle.auto(clear, clear) { navigationDark },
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
    val update by viewModel<UpdateViewModel>().update.collectAsStateWithLifecycle()
    val scene = LocalAmbiences.current.scenery
    val sky = scene?.landscape()?.let { Color(it.sky) }
        ?: skyColor(isDark(appearance.theme))
    Scaffold(
        containerColor = if (tab == Tab.HOME) sky else MaterialTheme.colorScheme.background,
        bottomBar = { TabBar(tab, update.version != null, select) },
    ) { padding ->
        // Le contenu va jusqu'en bas et passe sous la mer : chaque écran réserve [bottomInset] à sa façon.
        val direction = LocalLayoutDirection.current
        val bottomInset = padding.calculateBottomPadding()
        // Avec les 16 dp des pages, garder 34 dp pour la voile au sommet de la vague.
        val pageBottomInset = if (scene != null) bottomInset + 18.dp else bottomInset
        val tide = rememberTide(tab == Tab.HOME, bottomInset, living = scene != null && appearance.ambience.living)
        Box(
            Modifier.fillMaxSize().padding(
                start = padding.calculateStartPadding(direction),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(direction),
            ),
        ) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    viewModel { HomeViewModel(container.hydrationRepository, container.preferences) }, bottomInset, tide,
                )
                Tab.STATS -> StatsScreen(
                    viewModel { StatsViewModel(container.hydrationRepository, container.clock) }, appearance, pageBottomInset,
                )
                Tab.SETTINGS -> SettingsScreen(
                    viewModel {
                        SettingsViewModel(
                            container.hydrationRepository,
                            container.reminders,
                            container.preferences,
                            container.historyExporter,
                        )
                    },
                    pageBottomInset,
                    update = update,
                    debugTools = container.debugTools.takeIf { BuildConfig.DEBUG },
                )
            }
            if (tab != Tab.HOME) Sea(tide, beach = false, Modifier.matchParentSize())
        }
    }
}

/** Les onglets, posés sur la mer du décor. Décor coupé, la barre garde les couleurs du thème. */
@Composable
private fun TabBar(tab: Tab, hasUpdate: Boolean, select: (Tab) -> Unit) {
    val colors = LocalAmbiences.current.scenery?.landscape()?.tabs()
    NavigationBar(containerColor = if (colors == null) NavigationBarDefaults.containerColor else Color.Transparent) {
        Tab.entries.forEach { item ->
            NavigationBarItem(
                selected = tab == item,
                onClick = { select(item) },
                icon = {
                    Box {
                        Icon(painterResource(item.icon), null, Modifier.size(26.dp))
                        if (item == Tab.SETTINGS && hasUpdate) {
                            UpdateBadge(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-3).dp))
                        }
                    }
                },
                label = { Text(item.label) },
                colors = if (colors == null) NavigationBarItemDefaults.colors() else NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.content, selectedTextColor = colors.content,
                    indicatorColor = colors.indicator,
                    unselectedIconColor = colors.content, unselectedTextColor = colors.content,
                ),
            )
        }
    }
}
