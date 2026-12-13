package io.github.aurelbec.potiwotah.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.CatCoat
import io.github.aurelbec.potiwotah.domain.CatStyle
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.StageHistory
import io.github.aurelbec.potiwotah.domain.StageThresholds
import io.github.aurelbec.potiwotah.domain.ThemeMode
import io.github.aurelbec.potiwotah.domain.Vessel
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.preferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "preferences")

/**
 * Les réglages de l'ajout rapide et de l'ambiance (les rappels ont les leurs, dans `Reminders`).
 * Chaque changement appelle [onChanged] : le widget affiche ces contenants et ce potichat.
 */
class UserPreferences(
    context: Context,
    private val onChanged: suspend () -> Unit = {},
) {
    private val dataStore = context.preferencesDataStore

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
            prefs[CAT_COAT] = updated.catCoat.name
            prefs[ENCOURAGEMENTS] = updated.encouragements
            prefs[HAPTICS] = updated.haptics
            prefs[ANIMATIONS] = updated.animations
            prefs[THEME] = updated.theme.name
            prefs[WIDGET_SHOWS_CAT] = updated.widgetShowsCat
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
        val THEME = stringPreferencesKey("theme")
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
                catStyle = CatStyle.entries.firstOrNull { it.name == this[CAT_STYLE] } ?: defaults.catStyle,
                catCoat = CatCoat.entries.firstOrNull { it.name == this[CAT_COAT] } ?: defaults.catCoat,
                encouragements = this[ENCOURAGEMENTS] ?: defaults.encouragements,
                haptics = this[HAPTICS] ?: defaults.haptics,
                animations = this[ANIMATIONS] ?: defaults.animations,
                theme = this[THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: defaults.theme,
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
