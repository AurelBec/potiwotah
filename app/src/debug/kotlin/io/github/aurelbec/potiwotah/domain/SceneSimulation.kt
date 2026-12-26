package io.github.aurelbec.potiwotah.domain

/** Une saison seule masque la fête du jour. Une fête impose sa saison, sauf l’anniversaire. */
enum class SceneTheme(val season: Season? = null, val event: Celebration? = null) {
    AUTO, WINTER(Season.WINTER), SPRING(Season.SPRING), SUMMER(Season.SUMMER), AUTUMN(Season.AUTUMN),
    CHRISTMAS(Season.WINTER, Celebration.CHRISTMAS),
    NEW_YEAR(Season.WINTER, Celebration.NEW_YEAR),
    VALENTINE(Season.WINTER, Celebration.VALENTINE),
    EASTER(Season.SPRING, Celebration.EASTER),
    BASTILLE_DAY(Season.SUMMER, Celebration.BASTILLE_DAY),
    HALLOWEEN(Season.AUTUMN, Celebration.HALLOWEEN),
    BIRTHDAY(event = Celebration.BIRTHDAY),
}

enum class SceneTime { AUTO, DAWN, NOON, DUSK, NIGHT }

data class SceneSimulation(val theme: SceneTheme, val time: SceneTime) {
    fun applyTo(current: Ambience): Ambience {
        val season = theme.season ?: current.season
        val minute = when (time) {
            SceneTime.AUTO -> current.minute
            SceneTime.DAWN -> season.sunrise
            SceneTime.NOON -> 720
            SceneTime.DUSK -> season.sunset - 20
            SceneTime.NIGHT -> 1380
        }
        return Ambience(season, minute, if (theme == SceneTheme.AUTO) current.celebration else theme.event)
    }

    val stored: String? get() = if (this == Automatic) null else "${theme.name}/${time.name}"

    companion object {
        val Automatic = SceneSimulation(SceneTheme.AUTO, SceneTime.AUTO)

        fun fromStored(value: String?): SceneSimulation {
            if (value == null) return Automatic
            val theme = SceneTheme.entries.find { it.name == value.substringBefore('/') } ?: return Automatic
            val time = SceneTime.entries.find { it.name == value.substringAfter('/') } ?: return Automatic
            return SceneSimulation(theme, time)
        }
    }
}
