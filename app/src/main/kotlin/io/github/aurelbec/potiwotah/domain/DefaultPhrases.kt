package io.github.aurelbec.potiwotah.domain

// Catalogue livré avec l’application. Une ligne par phrase, null = tous les chats.
// Garder le même identifiant lors d’une correction pour conserver les choix de l’utilisateur.
internal val defaultPhrases = listOf(
    Phrase("common1", Moment.INTAKE, null, "Glouglou validé ! Ton rein gauche te remercie."),
    Phrase("common2", Moment.INTAKE, null, "Miaou ! Une gorgée de plus pour le potichat."),
    Phrase("common3", Moment.INTAKE, null, "Ton chat ronronne de bonheur."),
    Phrase("common4", Moment.INTAKE, null, "Hydratation en cours… le potichat approuve."),
    Phrase("intake-cactus", Moment.INTAKE, MascotStage.CACTUS, "Le cactus reverdit doucement 🌱"),
    Phrase("intake-camel", Moment.INTAKE, MascotStage.CAMEL, "Le chameau sort du désert, continue !"),
    Phrase("intake-pirate", Moment.INTAKE, MascotStage.PIRATE, "À l'abordage de la bouteille, moussaillon !"),
    Phrase("intake-fish", Moment.INTAKE, MascotStage.FISH, "Le bocal se remplit, bientôt la médaille !"),
    Phrase("intake-champion", Moment.INTAKE, MascotStage.CHAMPION, "Bientôt le stade de chat-sirène !"),
    Phrase("intake-mermaid", Moment.INTAKE, MascotStage.MERMAID, "Mode sirène activé, tu brilles ✨"),
    Phrase("home-cactus", Moment.HOME, MascotStage.CACTUS, "J’ai voulu faire plante verte. J’ai raté la couleur."),
    Phrase("home-camel", Moment.HOME, MascotStage.CAMEL, "Une oasis ! Ah non, c’est ta tasse. Encore mieux."),
    Phrase("home-pirate", Moment.HOME, MascotStage.PIRATE, "On prend l’eau, capitaine. Pour une fois, c’est le but."),
    Phrase("home-fish", Moment.HOME, MascotStage.FISH, "Moi qui déteste l’eau, j’ai pris un appart dedans."),
    Phrase("home-champion", Moment.HOME, MascotStage.CHAMPION, "Tu fais tout le boulot. Je porte la médaille. Quel duo !"),
    Phrase("home-mermaid", Moment.HOME, MascotStage.MERMAID, "J’ai des écailles et zéro pantalon à acheter. Merci."),
    Phrase("reminder-cactus", Moment.REMINDER, MascotStage.CACTUS, "Miaou ! Ton chat-cactus commence à faner, bois un verre !"),
    Phrase("reminder-camel", Moment.REMINDER, MascotStage.CAMEL, "Ton chat-chameau traverse le désert… un petit verre ?"),
    Phrase("reminder-pirate", Moment.REMINDER, MascotStage.PIRATE, "Moussaillon ! Le chat-pirate réclame sa bouteille d'eau 🏴‍☠️"),
    Phrase("reminder-fish", Moment.REMINDER, MascotStage.FISH, "Le chat-poisson veut remplir son bocal, encore un effort !"),
    Phrase("reminder-champion", Moment.REMINDER, MascotStage.CHAMPION, "Presque ! Un dernier verre pour la médaille d'or ?"),
    Phrase("reminder-mermaid", Moment.REMINDER, MascotStage.MERMAID, "Chat-sirène au top ! Une gorgée pour garder les écailles brillantes ✨"),
    Phrase("undo", Moment.UNDO, null, "Oups, c'est annulé ! 🙀"),
)
