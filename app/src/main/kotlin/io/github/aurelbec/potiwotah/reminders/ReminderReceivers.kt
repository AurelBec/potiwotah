package io.github.aurelbec.potiwotah.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.aurelbec.potiwotah.AppContainer
import io.github.aurelbec.potiwotah.appContainer
import io.github.aurelbec.potiwotah.syncLauncherIcon
import kotlinx.coroutines.launch

/** Reçoit l'alarme du prochain rappel. */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = runAsync(context) { reminders.onAlarm() }
}

/** Replace l'alarme quand Android l'a oubliée : redémarrage, mise à jour de l'app, changement d'heure. */
class RescheduleRemindersReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        runAsync(context) {
            // Le changement d’alias par défaut peut réactiver Photo à côté du pelage choisi.
            if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
                context.syncLauncherIcon(preferences.currentAppearance().catStyle)
            }
            reminders.reschedule()
        }
    }

    private companion object {
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}

private fun BroadcastReceiver.runAsync(context: Context, block: suspend AppContainer.() -> Unit) {
    val pending = goAsync()
    val container = context.appContainer()
    container.applicationScope.launch {
        try {
            container.block()
        } finally {
            pending.finish()
        }
    }
}
