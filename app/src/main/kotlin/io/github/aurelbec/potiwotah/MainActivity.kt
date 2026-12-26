package io.github.aurelbec.potiwotah

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import io.github.aurelbec.potiwotah.ui.IslandColors
import io.github.aurelbec.potiwotah.ui.LocalAmbiences
import io.github.aurelbec.potiwotah.ui.island
import io.github.aurelbec.potiwotah.ui.rememberAmbiences
import io.github.aurelbec.potiwotah.ui.landscape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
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
            val landscape = ambiences.scenery?.landscape().takeIf { tab == Tab.HOME }
            val statusDark = landscape?.lightText ?: dark
            // Le sol de l'accueil descend sous les boutons d'Android.
            val navigationDark = landscape?.let {
                inkOn(androidx.compose.ui.graphics.Color(it.shore)) == androidx.compose.ui.graphics.Color.White
            } ?: dark
            // Le thème choisi dans les réglages peut différer de celui du téléphone : les icônes des
            // barres système suivent celui de l'app.
            LaunchedEffect(navigationDark, statusDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { statusDark },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { navigationDark },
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
        bottomBar = { TabIsland(tab, select) },
    ) { padding ->
        // Le contenu va jusqu'en bas et passe derrière l'îlot : chaque écran réserve [bottomInset] à sa façon.
        val direction = LocalLayoutDirection.current
        val bottomInset = padding.calculateBottomPadding()
        Box(
            Modifier.fillMaxSize().padding(
                start = padding.calculateStartPadding(direction),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(direction),
            ),
        ) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    viewModel { HomeViewModel(container.hydrationRepository, container.preferences) }, bottomInset,
                )
                Tab.STATS -> StatsScreen(
                    viewModel { StatsViewModel(container.hydrationRepository, container.clock) }, appearance, bottomInset,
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
                    bottomInset,
                    debugTools = container.debugTools.takeIf { BuildConfig.DEBUG },
                )
            }
        }
    }
}

/** Les onglets, dans un îlot aux couleurs du décor. Seul l'onglet ouvert affiche son nom. */
@Composable
private fun TabIsland(tab: Tab, select: (Tab) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalAmbiences.current.scenery?.landscape()?.island()
        ?: IslandColors(scheme.surfaceContainerHigh, scheme.onSurface, scheme.secondaryContainer)
    Box(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = CircleShape, color = colors.container, contentColor = colors.content, shadowElevation = 6.dp) {
            Row(Modifier.padding(6.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Tab.entries.forEach { item ->
                    val open = item == tab
                    Row(
                        Modifier
                            // Avec une très grande police, le nom se tronque au lieu de pousser les autres onglets.
                            .then(if (open) Modifier.weight(1f, fill = false) else Modifier)
                            .clip(CircleShape)
                            .then(if (open) Modifier.background(colors.indicator) else Modifier)
                            .selectable(open, role = Role.Tab) { select(item) }
                            .heightIn(min = 48.dp)
                            .widthIn(min = 66.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(painterResource(item.icon), item.label.takeUnless { open }, Modifier.size(26.dp))
                        if (open) {
                            Text(
                                item.label, style = MaterialTheme.typography.titleMedium,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
