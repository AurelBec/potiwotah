package io.github.aurelbec.potiwotah.reminders

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aurelbec.potiwotah.MainActivity
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.Moment
import io.github.aurelbec.potiwotah.domain.ReminderMessages
import io.github.aurelbec.potiwotah.domain.ReminderMode
import io.github.aurelbec.potiwotah.domain.ReminderSchedule
import io.github.aurelbec.potiwotah.preferences.UserPreferences
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.reminderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "reminders",
    // Un fichier illisible rend les réglages par défaut au lieu de bloquer l'app et son historique.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Les rappels « Bois de l'eau » : leur programme (persisté), l'alarme unique posée sur le
 * prochain rappel, et la notification incarnée par le potichat.
 *
 * Une seule alarme existe à la fois : chaque rappel déclenché programme le suivant.
 */
class Reminders(
    private val context: Context,
    private val hydration: HydrationRepository,
    private val preferences: UserPreferences,
    private val clock: Clock,
) {
    private val dataStore = context.reminderDataStore
    private val alarmLock = Mutex()

    val schedule: Flow<ReminderSchedule> = dataStore.data.map { it.toSchedule() }.distinctUntilChanged()

    /** Enregistre le nouveau programme et replace l'alarme en conséquence. */
    suspend fun updateSchedule(transform: (ReminderSchedule) -> ReminderSchedule) {
        dataStore.edit { prefs -> prefs.write(transform(prefs.toSchedule())) }
        reschedule()
    }

    /**
     * Replace l'alarme sur le prochain rappel (démarrage, redémarrage du téléphone, changement
     * d'heure, prise ajoutée ou annulée), ou sur celui qui vient de passer s'il n'a pas encore sonné.
     */
    suspend fun reschedule() = alarmLock.withLock { arm() }

    private suspend fun arm() {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val alarm = alarmIntent()
        val prefs = dataStore.data.first()
        val next = prefs.toSchedule().alarmAt(
            ZonedDateTime.now(clock), prefs[ARMED_AT]?.let(Instant::ofEpochMilli), hydration.lastIntakeTime(),
        )
        dataStore.edit { if (next == null) it.remove(ARMED_AT) else it[ARMED_AT] = next.toEpochMilli() }
        if (next == null) {
            alarmManager.cancel(alarm)
        } else {
            // Alarme inexacte : quelques minutes de décalage sont acceptables et n'exigent
            // aucune permission spéciale.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toEpochMilli(), alarm)
        }
    }

    /**
     * Appelé quand l'alarme sonne : programme le rappel suivant, puis notifie si le programme le
     * veut (objectif atteint, prise récente).
     */
    suspend fun onAlarm() {
        // Replacée juste avant de sonner, l'alarme peut arriver deux fois : la seconde n'est plus due.
        val due = alarmLock.withLock {
            val armed = dataStore.data.first()[ARMED_AT]
            (armed != null && armed <= clock.millis()).also { due ->
                if (due) dataStore.edit { it.remove(ARMED_AT) }
                arm()
            }
        }
        if (!due) return
        val today = hydration.todayProgress()
        val now = LocalDateTime.now(clock)
        if (schedule.first().shouldNotify(today, hydration.lastIntakeTime(), now)) notify(today.stage)
    }

    /** Test du même canal, sans déplacer l'alarme ni remplacer un rappel encore affiché. */
    suspend fun sendNow(): Boolean = notify(hydration.todayProgress().stage, TEST_NOTIFICATION_ID)

    /**
     * Fait sonner l'alarme des rappels dans [delay], pour tester le vrai circuit (alarme, receiver,
     * notification). Une fois déclenchée, elle reprogramme le rappel suivant comme d'habitude.
     */
    suspend fun scheduleTestAlarm(delay: Duration) = alarmLock.withLock {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerAt = clock.millis() + delay.toMillis()
        dataStore.edit { it[ARMED_AT] = triggerAt }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, alarmIntent())
    }

    /** L'écran Android du canal des rappels (son, vibration, importance). */
    fun channelSettingsIntent(): Intent {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        createChannel()
        return Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
    }

    data class Alerts(val allowed: Boolean, val highImportance: Boolean, val vibrates: Boolean)

    fun alerts(): Alerts {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return Alerts(false, false, false)
        createChannel()
        val channel = manager.getNotificationChannel(CHANNEL_ID) ?: return Alerts(false, false, false)
        return Alerts(
            allowed = channel.importance != NotificationManagerCompat.IMPORTANCE_NONE,
            highImportance = channel.importance >= NotificationManagerCompat.IMPORTANCE_HIGH,
            vibrates = channel.shouldVibrate(),
        )
    }

    private fun createChannel() {
        NotificationManagerCompat.from(context).createNotificationChannel(
            // Android conserve les choix de l’utilisateur si le canal existe déjà.
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Rappels « Bois de l'eau »")
                .setVibrationEnabled(true)
                .build(),
        )
    }

    @SuppressLint("MissingPermission") // alerts() vérifie l’autorisation de l’app et du canal.
    private suspend fun notify(stage: MascotStage, id: Int = NOTIFICATION_ID): Boolean {
        if (!alerts().allowed) return false
        val manager = NotificationManagerCompat.from(context)
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val appearance = preferences.currentAppearance()
        val themes = appearance.ambience.resolve(LocalDateTime.now(clock)).phraseThemes
        val message = preferences.phrases.first().pick(Moment.REMINDER, stage, themes)
            ?.let(appearance::personalize)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${ReminderMessages.title(appearance.catName)} ${stage.emoji}")
            .apply {
                if (message != null) {
                    setContentText(message)
                    setStyle(NotificationCompat.BigTextStyle().bigText(message))
                }
            }
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
        return true
    }

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    internal companion object {
        private const val CHANNEL_ID = "reminders"
        private const val NOTIFICATION_ID = 1
        private const val TEST_NOTIFICATION_ID = 2

        /** L'instant de l'alarme posée, effacé quand elle sonne. */
        private val ARMED_AT = longPreferencesKey("armed_at")
        private val ENABLED = booleanPreferencesKey("enabled")
        private val MODE = stringPreferencesKey("mode")
        private val CUSTOM_TIMES = stringSetPreferencesKey("custom_times")
        private val INTERVAL_START = stringPreferencesKey("interval_start")
        private val INTERVAL_END = stringPreferencesKey("interval_end")
        private val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        private val DAYS = stringSetPreferencesKey("days")
        private val QUIET_ONCE_GOAL_REACHED = booleanPreferencesKey("quiet_once_goal_reached")
        private val SKIP_AFTER_RECENT_INTAKE = booleanPreferencesKey("skip_after_recent_intake")

        private fun String.toTimeOrNull(): LocalTime? = runCatching { LocalTime.parse(this) }.getOrNull()

        fun Preferences.toSchedule(): ReminderSchedule {
            val defaults = ReminderSchedule()
            // Le mode fixe de 10 h à 18 h ignorait les anciens champs de l'intervalle.
            val savedInterval = takeUnless { it[MODE] == "DEFAULT" }
            return ReminderSchedule(
                enabled = this[ENABLED] ?: defaults.enabled,
                mode = this[MODE]?.let { name -> ReminderMode.entries.firstOrNull { it.name == name } }
                    ?: defaults.mode,
                customTimes = this[CUSTOM_TIMES].orEmpty().mapNotNull { it.toTimeOrNull() }.sorted(),
                intervalStart = savedInterval?.get(INTERVAL_START)?.toTimeOrNull() ?: defaults.intervalStart,
                intervalEnd = savedInterval?.get(INTERVAL_END)?.toTimeOrNull() ?: defaults.intervalEnd,
                intervalMinutes = savedInterval?.get(INTERVAL_MINUTES) ?: defaults.intervalMinutes,
                days = this[DAYS]?.mapNotNull { name -> DayOfWeek.entries.firstOrNull { it.name == name } }?.toSet()
                    ?: defaults.days,
                quietOnceGoalReached = this[QUIET_ONCE_GOAL_REACHED] ?: defaults.quietOnceGoalReached,
                skipAfterRecentIntake = this[SKIP_AFTER_RECENT_INTAKE] ?: defaults.skipAfterRecentIntake,
            )
        }

        fun MutablePreferences.write(schedule: ReminderSchedule) {
            this[ENABLED] = schedule.enabled
            this[MODE] = schedule.mode.name
            this[CUSTOM_TIMES] = schedule.customTimes.map { it.toString() }.toSet()
            this[INTERVAL_START] = schedule.intervalStart.toString()
            this[INTERVAL_END] = schedule.intervalEnd.toString()
            this[INTERVAL_MINUTES] = schedule.intervalMinutes
            this[DAYS] = schedule.days.map { it.name }.toSet()
            this[QUIET_ONCE_GOAL_REACHED] = schedule.quietOnceGoalReached
            this[SKIP_AFTER_RECENT_INTAKE] = schedule.skipAfterRecentIntake
        }
    }
}
