package io.github.aurelbec.potiwotah.domain

/** Les boutons d'ajout rapide : les quantités de chaque contenant, partagées entre l’accueil et le widget. */
data class QuickAdd(
    val amounts: Map<Vessel, Int> = emptyMap(),
) {
    fun amountOf(vessel: Vessel): Int = amounts[vessel] ?: vessel.defaultMl

    fun withAmount(vessel: Vessel, amountMl: Int): QuickAdd =
        copy(amounts = amounts + (vessel to amountMl.coerceIn(MIN_ML, MAX_ML)))

    companion object {
        const val STEP_ML = 50
        const val MIN_ML = 50
        const val MAX_ML = 1500
    }
}

enum class CatStyle(val label: String) {
    PHOTO("Photo"), GINGER("Roux"), GRAY_TABBY("Gris"), TUXEDO("Tux");

    companion object {
        val DEFAULT = PHOTO

        fun fromStored(style: String?, coat: String?): CatStyle {
            // Jusqu'au build 16 le pelage était un deuxième choix, réservé au style Cartoon.
            if (style == "CARTOON") return entries.firstOrNull { it.name == coat } ?: GINGER
            return entries.firstOrNull { it.name == style } ?: DEFAULT
        }
    }
}

enum class ThemeMode(val label: String) { LIGHT("Clair"), DARK("Sombre"), SYSTEM("Système") }

/** L'ambiance de l'app : le potichat, ses bulles, les retours au toucher, le thème. */
data class Appearance(
    val catName: String = DEFAULT_CAT_NAME,
    val encouragements: Boolean = true,
    val haptics: Boolean = true,
    val animations: Boolean = true,
    val photoGestures: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val widgetShowsCat: Boolean = true,
    val widgetButtons: Set<Vessel> = Vessel.entries.toSet(),
    val catStyle: CatStyle = CatStyle.DEFAULT,
    val ambience: AmbienceSettings = AmbienceSettings(),
) {
    val name: String get() = displayName(catName)
    val ofCat: String get() = if (name.first().lowercaseChar() in "aàâäeéèêëiîïoôöuùûüœ") "d’$name" else "de $name"

    fun personalize(template: String): String = template.replace(NAME_TOKEN, name)

    companion object {
        const val NAME_TOKEN = "{nom}"
        const val DEFAULT_CAT_NAME = "Potichat"
        const val MAX_NAME_LENGTH = 20

        /** [raw] raccourci sans couper un emoji en deux. */
        fun limitName(raw: String): String = raw.take(MAX_NAME_LENGTH).let { if (it.lastOrNull()?.isHighSurrogate() == true) it.dropLast(1) else it }

        /** Le nom à afficher : sans espaces autour, raccourci, et le nom par défaut s'il est vide. */
        fun displayName(raw: String): String = limitName(raw.trim()).ifEmpty { DEFAULT_CAT_NAME }
    }
}
