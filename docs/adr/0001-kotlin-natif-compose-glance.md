# Kotlin natif (Jetpack Compose + Glance) plutôt qu'un framework multiplateforme

L'app cible uniquement Android, et ses deux fonctions les plus « système » (le widget d'écran
d'accueil qui écrit sans ouvrir l'app, et les rappels à heure fixe qui survivent au redémarrage) sont
natives par nature. On écrit donc tout en Kotlin : Jetpack Compose pour l'app, Glance pour le widget,
et l'app comme le widget partagent directement le même `HydrationRepository`.

## Options écartées

- **Flutter** : très bon pour les animations, mais le widget doit de toute façon être écrit en
  Kotlin/Glance (le plugin `home_widget` ne fait que passer des données), ce qui donne deux langages
  et un pont de données entre l'app et le widget.
- **React Native / Expo** : même problème pour le widget, plus des notifications planifiées moins fiables.
- **Kotlin Multiplatform** : n'apporte rien tant qu'iOS n'est pas visé.

## Conséquences

Si un jour une version iPhone est voulue, le domaine (`domain/`, du Kotlin pur) pourra passer en
Kotlin Multiplatform ; l'UI et le widget seraient à réécrire.
