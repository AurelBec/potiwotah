package io.github.aurelbec.potiwotah.domain

import java.util.UUID

enum class Moment(val label: String) {
    HOME("À l’accueil"), INTAKE("Après une prise"), UNDO("Après une annulation"), REMINDER("Rappels"),
}

data class Phrase(val id: String, val moment: Moment, val stage: MascotStage?, val text: String, val theme: PhraseTheme = PhraseTheme.GENERAL)

data class PhraseBook(
    val custom: List<Phrase> = emptyList(),
    val disabled: Set<String> = emptySet(),
) {
    val all get() = defaultPhrases + custom

    private fun eligible(moment: Moment, stage: MascotStage, themes: Set<PhraseTheme>) = all.filter {
        it.id !in disabled && it.moment == moment && (it.stage == null || it.stage == stage) &&
            (it.theme == PhraseTheme.GENERAL || it.theme in themes)
    }

    fun choices(moment: Moment, stage: MascotStage, themes: Set<PhraseTheme> = emptySet()) =
        eligible(moment, stage, themes).map { it.text }.distinct()

    fun nextHome(stage: MascotStage, previous: String?, themes: Set<PhraseTheme> = emptySet()): String? =
        pick(Moment.HOME, stage, themes, previous)

    fun pick(moment: Moment, stage: MascotStage, themes: Set<PhraseTheme>, previous: String? = null): String? {
        val options = eligible(moment, stage, themes)
        val available = options.filterNot { it.text == previous }.ifEmpty { options }
        if (available.isEmpty()) return null
        val groups = available.groupBy { it.theme }
        val festive = groups.keys.any { it.event != null }
        // Un poids par groupe, quelle que soit sa taille. Les groupes vides ne participent pas.
        val weights = groups.keys.associateWith {
            when {
                it.event != null -> 50
                it == PhraseTheme.GENERAL -> if (festive) 25 else 50
                !festive -> 25
                it.season != null -> 15
                else -> 10
            }
        }
        var ticket = kotlin.random.Random.nextInt(weights.values.sum())
        val theme = if (festive && moment == Moment.HOME && previous == null) {
            groups.keys.first { it.event != null }
        } else weights.keys.first {
            ticket -= weights.getValue(it)
            ticket < 0
        }
        return groups.getValue(theme).map { it.text }.distinct().random()
    }

    fun toggle(id: String) = copy(disabled = if (id in disabled) disabled - id else disabled + id)

    fun save(id: String?, moment: Moment, stage: MascotStage?, input: String, theme: PhraseTheme = PhraseTheme.GENERAL): PhraseBook {
        val text = input.trim()
        if (text.isEmpty() || text.length > MAX_LENGTH) return this
        if (id == null) return copy(custom = custom + Phrase(UUID.randomUUID().toString(), moment, stage, text, theme))
        return copy(custom = custom.map { if (it.id == id) it.copy(text = text, theme = theme) else it })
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
