package io.github.aurelbec.potiwotah.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aurelbec.potiwotah.domain.Appearance
import io.github.aurelbec.potiwotah.domain.CatStyle
import io.github.aurelbec.potiwotah.domain.QuickAdd
import io.github.aurelbec.potiwotah.domain.ThemeMode
import io.github.aurelbec.potiwotah.domain.Vessel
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

    suspend fun currentAppearance(): Appearance = appearance.first()

    suspend fun updateQuickAdd(transform: (QuickAdd) -> QuickAdd) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toQuickAdd())
            Vessel.entries.forEach { prefs[amountKey(it)] = updated.amountOf(it) }
            prefs[ON_WIDGET] = updated.onWidget.joinToString(",") { it.name }
        }
        onChanged()
    }

    suspend fun updateAppearance(transform: (Appearance) -> Appearance) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toAppearance())
            prefs[CAT_NAME] = updated.catName
            prefs[CAT_STYLE] = updated.catStyle.name
            prefs[ENCOURAGEMENTS] = updated.encouragements
            prefs[HAPTICS] = updated.haptics
            prefs[ANIMATIONS] = updated.animations
            prefs[THEME] = updated.theme.name
            prefs[WIDGET_SHOWS_CAT] = updated.widgetShowsCat
        }
        onChanged()
    }

    private companion object {
        val ON_WIDGET = stringPreferencesKey("widget_vessels")
        val CAT_NAME = stringPreferencesKey("cat_name")
        val CAT_STYLE = stringPreferencesKey("cat_style")
        val ENCOURAGEMENTS = booleanPreferencesKey("encouragements")
        val HAPTICS = booleanPreferencesKey("haptics")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val THEME = stringPreferencesKey("theme")
        val WIDGET_SHOWS_CAT = booleanPreferencesKey("widget_shows_cat")

        fun amountKey(vessel: Vessel) = intPreferencesKey("amount_${vessel.name}")

        fun Preferences.toQuickAdd(): QuickAdd {
            val onWidget = this[ON_WIDGET]?.split(",")?.mapNotNull { Vessel.fromName(it) }.orEmpty()
            return QuickAdd(
                amounts = Vessel.entries.mapNotNull { vessel -> this[amountKey(vessel)]?.let { vessel to it } }.toMap(),
                onWidget = onWidget.ifEmpty { QuickAdd.DEFAULT_WIDGET },
            )
        }

        fun Preferences.toAppearance(): Appearance {
            val defaults = Appearance()
            return Appearance(
                catName = this[CAT_NAME] ?: defaults.catName,
                catStyle = CatStyle.entries.firstOrNull { it.name == this[CAT_STYLE] } ?: defaults.catStyle,
                encouragements = this[ENCOURAGEMENTS] ?: defaults.encouragements,
                haptics = this[HAPTICS] ?: defaults.haptics,
                animations = this[ANIMATIONS] ?: defaults.animations,
                theme = this[THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: defaults.theme,
                widgetShowsCat = this[WIDGET_SHOWS_CAT] ?: defaults.widgetShowsCat,
            )
        }
    }
}
