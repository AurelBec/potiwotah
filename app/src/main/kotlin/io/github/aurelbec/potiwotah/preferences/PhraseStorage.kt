package io.github.aurelbec.potiwotah.preferences

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.Moment
import io.github.aurelbec.potiwotah.domain.Phrase
import io.github.aurelbec.potiwotah.domain.PhraseBook

private val personal = stringSetPreferencesKey("personal_phrases")
private val disabled = stringSetPreferencesKey("disabled_phrases")

internal fun MutablePreferences.writePhrases(book: PhraseBook) {
    this[disabled] = book.disabled
    this[personal] = book.custom.map { "${it.id}|${it.moment.name}|${it.stage?.name.orEmpty()}|${it.text}" }.toSet()
}

internal fun Preferences.readPhrases(): PhraseBook {
    val custom = this[personal].orEmpty().mapNotNull { row ->
        val parts = row.split('|', limit = 4)
        if (parts.size != 4) return@mapNotNull null
        val (id, kind, scope, text) = parts
        val moment = Moment.entries.find { it.name == kind } ?: return@mapNotNull null
        val stage = if (scope.isEmpty()) null else MascotStage.entries.find { it.name == scope } ?: return@mapNotNull null
        Phrase(id, moment, stage, text)
    }
    return PhraseBook(custom, this[disabled].orEmpty())
}
