package io.github.aurelbec.potiwotah.domain

import java.util.UUID

enum class Moment(val label: String) {
    HOME("À l’accueil"), INTAKE("Après une prise"), UNDO("Après une annulation"), REMINDER("Rappels"),
}

data class Phrase(val id: String, val moment: Moment, val stage: MascotStage?, val text: String)

data class PhraseBook(
    val custom: List<Phrase> = emptyList(),
    val disabled: Set<String> = emptySet(),
) {
    val all get() = defaultPhrases + custom

    fun choices(moment: Moment, stage: MascotStage): List<String> = all.filter {
        it.id !in disabled && it.moment == moment && (it.stage == null || it.stage == stage)
    }.map { it.text }.distinct()

    fun nextHome(stage: MascotStage, previous: String?): String? {
        val lines = choices(Moment.HOME, stage)
        return lines.filterNot { it == previous }.randomOrNull() ?: lines.firstOrNull()
    }

    fun toggle(id: String) = copy(disabled = if (id in disabled) disabled - id else disabled + id)

    fun save(id: String?, moment: Moment, stage: MascotStage?, input: String): PhraseBook {
        val text = input.trim()
        if (text.isEmpty() || text.length > MAX_LENGTH) return this
        if (id == null) return copy(custom = custom + Phrase(UUID.randomUUID().toString(), moment, stage, text))
        return copy(custom = custom.map { if (it.id == id) it.copy(text = text) else it })
    }

    fun delete(id: String): PhraseBook {
        if (custom.none { it.id == id }) return this
        return copy(custom = custom.filterNot { it.id == id }, disabled = disabled - id)
    }

    companion object {
        const val MAX_LENGTH = 72
    }
}

object ReminderMessages {
    fun title(catName: String): String = "${Appearance.displayName(catName)} a soif"
}
