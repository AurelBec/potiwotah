package io.github.aurelbec.potiwotah.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aurelbec.potiwotah.domain.AmbienceSettings
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.CatStyle
import io.github.aurelbec.potiwotah.domain.PhraseBook
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.SceneSimulation
import io.github.aurelbec.potiwotah.domain.StageHistory
import io.github.aurelbec.potiwotah.domain.StageThresholds
import io.github.aurelbec.potiwotah.domain.ThemeMode
import io.github.aurelbec.potiwotah.domain.Vessel
import java.time.LocalDate
import java.time.MonthDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.preferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "preferences",
    // Un fichier illisible rend les réglages par défaut au lieu de bloquer l'app et son historique.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Les réglages de l'ajout rapide et de l'ambiance (les rappels ont les leurs, dans `Reminders`).
 * Chaque changement appelle [onChanged] : le widget affiche ces contenants et ce potichat.
 */
class UserPreferences(
    context: Context,
    private val onChanged: () -> Unit = {},
) {
    private val dataStore = context.preferencesDataStore

    val phrases = dataStore.data.map { it.readPhrases() }.distinctUntilChanged()

    suspend fun updatePhrases(transform: (PhraseBook) -> PhraseBook) {
        dataStore.edit { it.writePhrases(transform(it.readPhrases())) }
    }

    val quickAdd: Flow<QuickAdd> = dataStore.data.map { it.toQuickAdd() }.distinctUntilChanged()

    val appearance: Flow<Appearance> = dataStore.data.map { it.toAppearance() }.distinctUntilChanged()

    val stageHistory: Flow<StageHistory> = dataStore.data.map { it[STAGES].orEmpty() }
        .distinctUntilChanged()
        .map { rows -> StageHistory(rows.mapNotNull(::decodeThresholds).toMap()) }

    suspend fun saveThresholds(day: LocalDate, thresholds: StageThresholds) {
        dataStore.edit { prefs ->
            val others = prefs[STAGES].orEmpty().filterNot { it.startsWith("$day:") }
            prefs[STAGES] = others.toSet() + encodeThresholds(day, thresholds)
        }
        onChanged()
    }

    suspend fun currentAppearance(): Appearance = appearance.first()

    suspend fun updateQuickAdd(transform: (QuickAdd) -> QuickAdd) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toQuickAdd())
            Vessel.entries.forEach { prefs[amountKey(it)] = updated.amountOf(it) }
        }
        onChanged()
    }

    suspend fun updateAppearance(transform: (Appearance) -> Appearance) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toAppearance())
            prefs[CAT_NAME] = updated.catName
            prefs[CAT_STYLE] = updated.catStyle.name
            prefs.remove(CAT_COAT)
            prefs[ENCOURAGEMENTS] = updated.encouragements
            prefs[HAPTICS] = updated.haptics
            prefs[ANIMATIONS] = updated.animations
            prefs[PHOTO_GESTURES] = updated.photoGestures
            val simulation = updated.ambience.simulation.stored
            if (simulation == null) prefs.remove(SIMULATION) else prefs[SIMULATION] = simulation
            prefs[SCENERY] = updated.ambience.scenery
            prefs[LIVING_SCENERY] = updated.ambience.living
            prefs[PHRASE_AMBIENCE] = updated.ambience.phrases
            prefs[CAT_AMBIENCE] = updated.ambience.cats
            prefs[CELEBRATIONS] = updated.ambience.celebrations
            val birthday = updated.ambience.birthday
            if (birthday == null) prefs.remove(BIRTHDAY) else prefs[BIRTHDAY] = birthday.toString()
            prefs[THEME] = updated.theme.name
            prefs[WIDGET_SHOWS_CAT] = updated.widgetShowsCat
            prefs[WIDGET_BUTTONS] = updated.widgetButtons.map { it.name }.toSet()
        }
        onChanged()
    }

    private companion object {
        val CAT_NAME = stringPreferencesKey("cat_name")
        val CAT_STYLE = stringPreferencesKey("cat_style")
        val CAT_COAT = stringPreferencesKey("cat_coat")
        val STAGES = stringSetPreferencesKey("stage_thresholds_by_day")
        val ENCOURAGEMENTS = booleanPreferencesKey("encouragements")
        val HAPTICS = booleanPreferencesKey("haptics")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val PHOTO_GESTURES = booleanPreferencesKey("photo_gestures")
        val SIMULATION = stringPreferencesKey("debug_scene")
        val SCENERY = booleanPreferencesKey("scenery")
        val LIVING_SCENERY = booleanPreferencesKey("living_scenery")
        val PHRASE_AMBIENCE = booleanPreferencesKey("phrase_ambience")
        val CAT_AMBIENCE = booleanPreferencesKey("cat_ambience")
        val CELEBRATIONS = booleanPreferencesKey("celebrations")
        val BIRTHDAY = stringPreferencesKey("birthday")
        val THEME = stringPreferencesKey("theme")
        val WIDGET_BUTTONS = stringSetPreferencesKey("widget_buttons")
        val WIDGET_SHOWS_CAT = booleanPreferencesKey("widget_shows_cat")

        fun amountKey(vessel: Vessel) = intPreferencesKey("amount_${vessel.name}")

        fun Preferences.toQuickAdd(): QuickAdd {
            return QuickAdd(
                amounts = Vessel.entries.mapNotNull { vessel -> this[amountKey(vessel)]?.let { vessel to it } }.toMap(),
            )
        }

        fun Preferences.toAppearance(): Appearance {
            val defaults = Appearance()
            return Appearance(
                catName = this[CAT_NAME] ?: defaults.catName,
                catStyle = CatStyle.fromStored(this[CAT_STYLE], this[CAT_COAT]),
                encouragements = this[ENCOURAGEMENTS] ?: defaults.encouragements,
                haptics = this[HAPTICS] ?: defaults.haptics,
                animations = this[ANIMATIONS] ?: defaults.animations,
                photoGestures = this[PHOTO_GESTURES] ?: defaults.photoGestures,
                ambience = AmbienceSettings(
                    simulation = SceneSimulation.fromStored(this[SIMULATION]),
                    scenery = this[SCENERY] ?: defaults.ambience.scenery,
                    // Avant ce réglage, « Animations » coupait aussi le décor : une mise à jour ne le relance pas.
                    living = this[LIVING_SCENERY] ?: this[ANIMATIONS] ?: defaults.ambience.living,
                    phrases = this[PHRASE_AMBIENCE] ?: defaults.ambience.phrases,
                    cats = this[CAT_AMBIENCE] ?: defaults.ambience.cats,
                    celebrations = this[CELEBRATIONS] ?: defaults.ambience.celebrations,
                    birthday = this[BIRTHDAY]?.let { runCatching { MonthDay.parse(it) }.getOrNull() },
                ),
                theme = this[THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: defaults.theme,
                widgetButtons = this[WIDGET_BUTTONS]?.mapNotNull(Vessel::fromName)?.toSet() ?: defaults.widgetButtons,
                widgetShowsCat = this[WIDGET_SHOWS_CAT] ?: defaults.widgetShowsCat,
            )
        }
    }
}

internal fun encodeThresholds(day: LocalDate, thresholds: StageThresholds): String =
    "$day:${thresholds.values().joinToString(",")}"

internal fun decodeThresholds(row: String): Pair<LocalDate, StageThresholds>? {
    val day = runCatching { LocalDate.parse(row.substringBefore(':')) }.getOrNull() ?: return null
    val starts = row.substringAfter(':').split(',').map { it.toIntOrNull() ?: return null }
    return day to (StageThresholds.from(starts) ?: return null)
}
