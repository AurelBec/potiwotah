package io.github.aurelbec.potiwotah.domain

/** Les boutons d'ajout rapide : la quantité de chaque contenant, et ceux qui vont sur le widget. */
data class QuickAdd(
    val amounts: Map<Vessel, Int> = emptyMap(),
    /** Les contenants du widget, du plus ancien choisi au plus récent. */
    val onWidget: List<Vessel> = DEFAULT_WIDGET,
) {
    fun amountOf(vessel: Vessel): Int = amounts[vessel] ?: vessel.defaultMl

    fun withAmount(vessel: Vessel, amountMl: Int): QuickAdd =
        copy(amounts = amounts + (vessel to amountMl.coerceIn(MIN_ML, MAX_ML)))

    /** Ajoute ou retire [vessel] du widget : toujours 1 ou 2 contenants, le plus ancien cède sa place. */
    fun toggleWidget(vessel: Vessel): QuickAdd = when {
        vessel !in onWidget -> copy(onWidget = (onWidget + vessel).takeLast(MAX_ON_WIDGET))
        onWidget.size > 1 -> copy(onWidget = onWidget - vessel)
        else -> this
    }

    /** Les contenants du widget, dans l'ordre des boutons de l'accueil. */
    val widgetVessels: List<Vessel> get() = Vessel.entries.filter { it in onWidget }

    companion object {
        const val STEP_ML = 50
        const val MIN_ML = 50
        const val MAX_ML = 1500
        const val MAX_ON_WIDGET = 2
        val DEFAULT_WIDGET = listOf(Vessel.CUP, Vessel.FLASK)
    }
}

enum class CatStyle(val label: String) { PHOTO("Photo"), CARTOON("Cartoon") }

enum class ThemeMode(val label: String) { LIGHT("Clair"), DARK("Sombre"), SYSTEM("Système") }

/** L'ambiance de l'app : le potichat, ses bulles, les retours au toucher, le thème. */
data class Appearance(
    val catName: String = DEFAULT_CAT_NAME,
    val encouragements: Boolean = true,
    val haptics: Boolean = true,
    val animations: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val widgetShowsCat: Boolean = true,
    val catStyle: CatStyle = CatStyle.CARTOON,
) {
    companion object {
        const val DEFAULT_CAT_NAME = "Potichat"
        const val MAX_NAME_LENGTH = 20

        /** Le nom à afficher : sans espaces autour, raccourci, et le nom par défaut s'il est vide. */
        fun displayName(raw: String): String = raw.trim().take(MAX_NAME_LENGTH).ifEmpty { DEFAULT_CAT_NAME }
    }
}
