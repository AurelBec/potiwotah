package io.github.aurelbec.potiwotah

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.eventFlow
import io.github.aurelbec.potiwotah.data.HistoryExporter
import io.github.aurelbec.potiwotah.data.HydrationDatabase
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.debug.DebugTools
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import io.github.aurelbec.potiwotah.reminders.Reminders
import io.github.aurelbec.potiwotah.widget.HydrationWidget
import java.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PotiwotahApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.applicationScope.launch { container.reminders.reschedule() }
        // Désactiver l’alias qui a ouvert l’écran peut le fermer, même avec DONT_KILL_APP.
        // Attendre que toute l’application soit masquée, y compris en cas de rotation.
        val lifecycle = ProcessLifecycleOwner.get().lifecycle
        container.applicationScope.launch(Dispatchers.IO) {
            lifecycle.eventFlow.collectLatest { event ->
                if (event == Lifecycle.Event.ON_STOP) {
                    val style = container.preferences.currentAppearance().catStyle
                    if (lifecycle.currentStateFlow.value == Lifecycle.State.CREATED && !isShowingAnotherApp()) syncLauncherIcon(style)
                }
            }
        }
    }
}

/** Assemble les modules de l'app, à la main : pas de framework d'injection à cette taille. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val clock: Clock = PhoneClock

    // Sans attendre le widget : l'écran réagit dès l'écriture, et le quitter n'annule pas le rafraîchissement.
    private val refreshWidget: () -> Unit = { applicationScope.launch { HydrationWidget().updateAll(appContext) } }

    val preferences = UserPreferences(appContext, onChanged = refreshWidget)

    val hydrationRepository = HydrationRepository(
        dao = HydrationDatabase.build(appContext).hydrationDao(),
        clock = clock,
        preferences = preferences,
        onChanged = ::onHydrationChanged,
    )

    val reminders: Reminders = Reminders(appContext, hydrationRepository, preferences, clock)

    private fun onHydrationChanged() {
        refreshWidget()
        // En mode Prise, le prochain rappel dépend de la dernière prise.
        applicationScope.launch { reminders.reschedule() }
    }

    val historyExporter = HistoryExporter(appContext, hydrationRepository)

    /** Le menu debug ; l'interface ne l'affiche que dans les builds debug. */
    val debugTools = DebugTools(hydrationRepository, reminders, clock)
}

fun Context.appContainer(): AppContainer = (applicationContext as PotiwotahApp).container
