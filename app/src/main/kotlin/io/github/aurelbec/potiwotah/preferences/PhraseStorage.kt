package io.github.aurelbec.potiwotah.preferences

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.Moment
import io.github.aurelbec.potiwotah.domain.Phrase
import io.github.aurelbec.potiwotah.domain.PhraseBook
import io.github.aurelbec.potiwotah.domain.PhraseTheme

private val personal = stringSetPreferencesKey("personal_phrases")
// Garder les phrases existantes intactes, y compris les textes qui contiennent « | ».
private val themes = stringSetPreferencesKey("personal_phrase_themes")
private val disabled = stringSetPreferencesKey("disabled_phrases")

internal fun MutablePreferences.writePhrases(book: PhraseBook) {
    this[themes] = book.custom.filter { it.theme != PhraseTheme.GENERAL }.map { "${it.id}|${it.theme.name}" }.toSet()
    this[disabled] = book.disabled
    this[personal] = book.custom.map { "${it.id}|${it.moment.name}|${it.stage?.name.orEmpty()}|${it.text}" }.toSet()
}

internal fun Preferences.readPhrases(): PhraseBook {
    val byId = this[themes].orEmpty().associate { it.substringBefore('|') to it.substringAfter('|') }
    val custom = this[personal].orEmpty().mapNotNull { row ->
        val parts = row.split('|', limit = 4)
        if (parts.size != 4) return@mapNotNull null
        val (id, kind, scope, text) = parts
        val moment = Moment.entries.find { it.name == kind } ?: return@mapNotNull null
        val stage = if (scope.isEmpty()) null else MascotStage.entries.find { it.name == scope } ?: return@mapNotNull null
        Phrase(id, moment, stage, text, PhraseTheme.entries.find { it.name == byId[id] } ?: PhraseTheme.GENERAL)
    }
    return PhraseBook(custom, this[disabled].orEmpty())
}
