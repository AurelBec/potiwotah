package io.github.aurelbec.potiwotah.domain

enum class PhraseTheme(val label: String, val season: Season? = null, val event: Celebration? = null) {
    GENERAL("Général"),
    WINTER("Hiver", Season.WINTER), SPRING("Printemps", Season.SPRING),
    SUMMER("Été", Season.SUMMER), AUTUMN("Automne", Season.AUTUMN),
    DAWN("Aube"), MORNING("Matin"), NOON("Midi"), AFTERNOON("Après-midi"),
    DUSK("Crépuscule"), NIGHT("Nuit"),
    CHRISTMAS("Noël", event = Celebration.CHRISTMAS),
    NEW_YEAR("Nouvel An", event = Celebration.NEW_YEAR),
    VALENTINE("Saint-Valentin", event = Celebration.VALENTINE),
    EASTER("Pâques", event = Celebration.EASTER),
    BASTILLE_DAY("14 juillet", event = Celebration.BASTILLE_DAY),
    HALLOWEEN("Halloween", event = Celebration.HALLOWEEN),
    BIRTHDAY("Anniversaire", event = Celebration.BIRTHDAY),
}

// Une clé stable entre deux moments évite de changer de bulle à chaque minute.
fun Ambience.phraseThemes(): Set<PhraseTheme> {
    val period = when {
        night -> PhraseTheme.NIGHT
        minute < season.sunrise + 75 -> PhraseTheme.DAWN
        minute < 720 -> PhraseTheme.MORNING
        minute < 840 -> PhraseTheme.NOON
        minute < season.sunset - 90 -> PhraseTheme.AFTERNOON
        else -> PhraseTheme.DUSK
    }
    return PhraseTheme.entries.filterTo(mutableSetOf()) {
        it.season == season || it == period || (celebration != null && celebration == it.event)
    }
}
