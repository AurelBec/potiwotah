package io.github.aurelbec.potiwotah.domain

import kotlin.random.Random

/** La bulle du potichat après chaque prise. */
object Encouragements {
    private val common = listOf(
        "Glouglou validé ! Ton rein gauche te remercie.",
        "Miaou ! Une gorgée de plus pour le potichat.",
        "Ton chat ronronne de bonheur.",
        "Hydratation en cours… le potichat approuve.",
    )

    private val byStage = mapOf(
        MascotStage.CACTUS to "Le cactus reverdit doucement 🌱",
        MascotStage.CAMEL to "Le chameau sort du désert, continue !",
        MascotStage.PIRATE to "À l'abordage de la bouteille, moussaillon !",
        MascotStage.FISH to "Le bocal se remplit, bientôt la médaille !",
        MascotStage.CHAMPION to "Bientôt le stade de chat-sirène !",
        MascotStage.MERMAID to "Mode sirène activé, tu brilles ✨",
    )

    fun greeting(stage: MascotStage): String = when (stage) {
        MascotStage.CACTUS -> "J’ai voulu faire plante verte. J’ai raté la couleur."
        MascotStage.CAMEL -> "Une oasis ! Ah non, c’est ta tasse. Encore mieux."
        MascotStage.PIRATE -> "On prend l’eau, capitaine. Pour une fois, c’est le but."
        MascotStage.FISH -> "Moi qui déteste l’eau, j’ai pris un appart dedans."
        MascotStage.CHAMPION -> "Tu fais tout le boulot. Je porte la médaille. Quel duo !"
        MascotStage.MERMAID -> "J’ai des écailles et zéro pantalon à acheter. Merci."
    }
    fun after(stage: MascotStage, random: Random = Random.Default): String =
        (common + byStage.getValue(stage)).random(random)
}

/** Le texte des notifications, incarné par le potichat. */
object ReminderMessages {
    /** Le titre de la notification, au nom du potichat choisi dans les réglages. */
    fun title(catName: String): String = "${Appearance.displayName(catName)} a soif"

    fun forStage(stage: MascotStage): String = when (stage) {
        MascotStage.CACTUS -> "Miaou ! Ton chat-cactus commence à faner, bois un verre !"
        MascotStage.CAMEL -> "Ton chat-chameau traverse le désert… un petit verre ?"
        MascotStage.PIRATE -> "Moussaillon ! Le chat-pirate réclame sa bouteille d'eau 🏴‍☠️"
        MascotStage.FISH -> "Le chat-poisson veut remplir son bocal, encore un effort !"
        MascotStage.CHAMPION -> "Presque ! Un dernier verre pour la médaille d'or ?"
        MascotStage.MERMAID -> "Chat-sirène au top ! Une gorgée pour garder les écailles brillantes ✨"
    }
}
