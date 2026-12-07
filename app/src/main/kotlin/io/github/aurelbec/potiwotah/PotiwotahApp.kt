package io.github.aurelbec.potiwotah

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import io.github.aurelbec.potiwotah.data.HydrationDatabase
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.debug.DebugTools
import io.github.aurelbec.potiwotah.reminders.Reminders
import io.github.aurelbec.potiwotah.widget.HydrationWidget
import java.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PotiwotahApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.applicationScope.launch { container.reminders.reschedule() }
    }
}

/** Assemble les modules de l'app, à la main : pas de framework d'injection à cette taille. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val clock: Clock = Clock.systemDefaultZone()

    val hydrationRepository = HydrationRepository(
        dao = HydrationDatabase.build(appContext).hydrationDao(),
        clock = clock,
        onChanged = { HydrationWidget().updateAll(appContext) },
    )

    val reminders = Reminders(appContext, hydrationRepository, clock)

    /** Le menu debug ; l'interface ne l'affiche que dans les builds debug. */
    val debugTools = DebugTools(hydrationRepository, reminders, clock)
}

fun Context.appContainer(): AppContainer = (applicationContext as PotiwotahApp).container
