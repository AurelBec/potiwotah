package io.github.aurelbec.potiwotah.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aurelbec.potiwotah.MainActivity
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.ReminderMessages
import io.github.aurelbec.potiwotah.domain.ReminderMode
import io.github.aurelbec.potiwotah.domain.ReminderSchedule
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore: DataStore<Preferences> by preferencesDataStore(name = "reminders")

/**
 * Les rappels « Bois de l'eau » : leur programme (persisté), l'alarme unique posée sur le
 * prochain rappel, et la notification incarnée par le potichat.
 *
 * Une seule alarme existe à la fois : chaque rappel déclenché programme le suivant.
 */
class Reminders(
    private val context: Context,
    private val hydration: HydrationRepository,
    private val clock: Clock,
) {
    private val dataStore = context.reminderDataStore

    val schedule: Flow<ReminderSchedule> = dataStore.data.map { it.toSchedule() }

    /** Enregistre le nouveau programme et replace l'alarme en conséquence. */
    suspend fun updateSchedule(transform: (ReminderSchedule) -> ReminderSchedule) {
        dataStore.edit { prefs -> prefs.write(transform(prefs.toSchedule())) }
        reschedule()
    }

    /** Replace l'alarme sur le prochain rappel (démarrage, redémarrage du téléphone, changement d'heure). */
    suspend fun reschedule() {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val alarm = alarmIntent()
        val next = schedule.first().nextAfter(LocalDateTime.now(clock))
        if (next == null) {
            alarmManager.cancel(alarm)
        } else {
            // Alarme inexacte : quelques minutes de décalage sont acceptables et n'exigent
            // aucune permission spéciale.
            val triggerAt = next.atZone(clock.zone).toInstant().toEpochMilli()
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, alarm)
        }
    }

    /** Appelé quand l'alarme sonne : notifie, puis programme le rappel suivant. */
    suspend fun onAlarm() {
        notify(hydration.todayProgress().stage)
        reschedule()
    }

    /** Envoie tout de suite la notification de rappel, sans toucher à l'alarme. False si la permission manque. */
    suspend fun sendNow(): Boolean {
        if (!canPostNotifications()) return false
        notify(hydration.todayProgress().stage)
        return true
    }

    /**
     * Fait sonner l'alarme des rappels dans [delay], pour tester le vrai circuit (alarme, receiver,
     * notification). Une fois déclenchée, elle reprogramme le rappel suivant comme d'habitude.
     */
    fun scheduleTestAlarm(delay: Duration) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, clock.millis() + delay.toMillis(), alarmIntent())
    }

    fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // vérifiée par canPostNotifications()
    private fun notify(stage: MascotStage) {
        if (!canPostNotifications()) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName("Rappels « Bois de l'eau »")
                .build(),
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val message = ReminderMessages.forStage(stage)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Bois de l'eau ${stage.emoji}")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val CHANNEL_ID = "reminders"
        const val NOTIFICATION_ID = 1

        val ENABLED = booleanPreferencesKey("enabled")
        val MODE = stringPreferencesKey("mode")
        val CUSTOM_TIMES = stringSetPreferencesKey("custom_times")

        fun Preferences.toSchedule() = ReminderSchedule(
            enabled = this[ENABLED] ?: false,
            mode = this[MODE]?.let { name -> ReminderMode.entries.firstOrNull { it.name == name } }
                ?: ReminderMode.DEFAULT,
            customTimes = this[CUSTOM_TIMES].orEmpty()
                .mapNotNull { runCatching { LocalTime.parse(it) }.getOrNull() }
                .sorted(),
        )

        fun MutablePreferences.write(schedule: ReminderSchedule) {
            this[ENABLED] = schedule.enabled
            this[MODE] = schedule.mode.name
            this[CUSTOM_TIMES] = schedule.customTimes.map { it.toString() }.toSet()
        }
    }
}
