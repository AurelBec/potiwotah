# Architecture

Ce qu'il faut savoir pour faire évoluer Potiwotah. Le vocabulaire est dans [GLOSSARY.md](../GLOSSARY.md),
les décisions difficiles à défaire dans [adr/](adr/), le besoin dans [SPEC.md](SPEC.md).

## Stack

| Besoin | Choix | Pourquoi |
|---|---|---|
| Langage, UI | Kotlin, Jetpack Compose, Material 3 | Natif Android, animations fluides ([ADR 0001](adr/0001-kotlin-natif-compose-glance.md)) |
| Widget d'écran d'accueil | Jetpack Glance | Widget en Compose, actions sans ouvrir l'app |
| Données | Room (SQLite) | Agrégats par journée en SQL pour les stats |
| Réglages (rappels, ajout rapide, ambiance) | DataStore Preferences | Quelques valeurs clé/valeur |
| Rappels | `AlarmManager` (alarme inexacte) + `BroadcastReceiver` | Heures précises, aucune permission spéciale |
| Navigation | Aucune lib : un état `Tab` + une `NavigationBar` posée sur la mer (`TabBar`) | 3 onglets, pas de pile d'écrans |
| Injection | `AppContainer` écrit à la main | Une dizaine d'objets, pas besoin de Hilt |
| Build | Gradle 9 (wrapper), AGP 9 (Kotlin intégré), KSP, catalogue `gradle/libs.versions.toml` | |
| CI / livraison | GitHub Actions → 3 préversions debug privées, APK stable sur potiwotah-releases sur tag `vX.Y.Z` | ([ADR 0002](adr/0002-apk-signe-par-la-ci.md)) |
| Tests | JUnit 4 sur le domaine (JVM, sans émulateur) | |

minSdk 26 (Android 8), targetSdk 36. Dependabot propose les montées de version chaque mois.

## Carte du code

`app/src/main/kotlin/io/github/aurelbec/potiwotah/`

| Paquet | Rôle |
|---|---|
| `domain/` | Kotlin pur, sans Android : stades du potichat, contenants et ajout rapide, historique d'objectifs, stats, fiche du jour, bilan du mois, programme de rappels, export CSV, textes. Testé en JVM. |
| `data/` | Room (`HydrationDatabase`), `HydrationRepository`, seul point d'accès aux prises et à l'objectif, et `HistoryExporter`. |
| `preferences/` | `UserPreferences` : ajout rapide et ambiance, en DataStore ; chaque changement rafraîchit le widget. |
| `reminders/` | `Reminders` (programme persisté, alarme, notification) et ses deux receivers. |
| `widget/` | Le widget Glance et son action « ajouter une prise ». |
| `ui/` | Un paquet par onglet (`home`, `stats`, `settings`), chacun avec son ViewModel, plus `theme`, `debug` et les briques communes (`Components.kt`). |
| `debug/` | `DebugTools` : historique de démo, rappels de test. Affiché seulement dans les builds debug (`BuildConfig.DEBUG`). |
| racine | `PotiwotahApp` (+ `AppContainer`) et `MainActivity` (les 3 onglets). |

## Flux

```
 MainActivity ─┐                                    ┌─► Room (prises, changements d'objectif)
 (3 onglets)   │                                    │
 Widget Glance ┼──► HydrationRepository ────────────┤
               │        │ chaque écriture           └─► domain (DayProgress, GoalHistory, stats…)
 Reminders ────┘        └─► onChanged() ─► widget rafraîchi, alarme replacée
     │
     ├─► DataStore (programme de rappels)
     └─► AlarmManager ─► ReminderAlarmReceiver ─► notification + alarme suivante
         (BOOT_COMPLETED, mise à jour, changement d'heure ─► RescheduleRemindersReceiver)
```

## Modules profonds

Deux modules concentrent la complexité derrière une petite interface ; l'UI, le widget et les
receivers restent minces.

**`HydrationRepository`**
- Interface : `observeToday`, `observeDays`, `observeDay`, `observeFirstDay`, `observeGoal`,
  `todayProgress`, `lastIntakeTime`, `allIntakes`, `addIntake`, `undoLastIntake`, `changeGoal`.
- Cache : la journée déduite de l'horloge, le passage de minuit sur les flux, l'objectif en vigueur
  chaque jour ([ADR 0003](adr/0003-prises-et-objectifs-dates.md)), le rafraîchissement du widget
  et de l’alarme après chaque écriture (`onChanged`). Un nouvel écran ou une nouvelle source de prises n'a rien à
  savoir de tout ça.

**`Reminders`**
- Interface : `schedule`, `updateSchedule`, `reschedule`, `onAlarm`, `canPostNotifications`.
- Cache : la persistance DataStore, l'alarme unique toujours posée sur le prochain rappel (jours
  actifs compris), le tri au moment de sonner (objectif atteint, prise récente), le canal de
  notification, le texte au nom du potichat selon son stade, la permission Android 13+.

Le **domaine** est le seam de test : toute règle métier (paliers, série, horaires) s'y écrit en
fonction pure et se teste sans Android. Une règle qui se glisse dans un ViewModel ou un écran
n'est plus testable.

## Vocabulaire → code

| Glossaire | Code |
|---|---|
| Prise | `Intake`, `IntakeEntity`, `addIntake` |
| Contenant, ajout rapide | `Vessel`, `QuickAdd` |
| Annulation | `undoLastIntake` |
| Journée, progression | `DayProgress` |
| Objectif | `GoalChange`, `GoalHistory` |
| Potichat, stade | `MascotStage` |
| Style du potichat, seuils et historique des seuils | `CatStyle`, `StageThresholds`, `StageHistory` |
| Bidon | `Bidon` (composable) |
| Encouragement | `Encouragements` |
| Série, taux de réussite | `HydrationStats` |
| Fiche du jour | `DayDetail`, `observeDay` |
| Bilan du mois | `MonthSummary` |
| Rappel, programme de rappels | `Reminders`, `ReminderSchedule` |
| Ambiance | `Appearance`, `UserPreferences` |

## Règles

- **Les données de l'utilisatrice sont sacrées** : toute évolution du schéma Room passe par une
  migration, jamais par `fallbackToDestructiveMigration`. Les schémas exportés dans `app/schemas/`
  sont commités.
- Un APK publié doit pouvoir s'installer par-dessus le précédent : même clé, `versionCode` croissant
  ([ADR 0002](adr/0002-apk-signe-par-la-ci.md)).
- Textes de l'interface en français, directement dans le code ; le code lui-même est en anglais.

## État actuel et suite

Les 3 onglets suivent les écrans retenus ci-dessous : accueil avec bidon gradué, stats en calendrier
du mois avec fiche du jour, réglages en sommaire et sous-pages. Le widget Glance reprend
les contenants cochés dans « Boutons actifs », tous activés par défaut. Sans bouton, toute la
surface ouvre l’app. Son dessin et son aperçu utilisent `WidgetArt.kt`. Le niveau
d’eau est plafonné à 100 % et le pourcentage reste exact au-delà. `WidgetLayout` calcule les
zones de toucher et les emplacements des dessins selon l’espace fourni par le lanceur. La résolution
suit les dimensions du widget et la densité de l’écran, avec un plafond pour les bitmaps de Glance.

### Phrases du potichat

Le [catalogue](../app/src/main/kotlin/io/github/aurelbec/potiwotah/domain/DefaultPhrases.kt)
contient une ligne par phrase. Garder son identifiant lors d’une correction. Pour un ajout,
choisir un identifiant unique, le moment (`HOME`, `INTAKE`, `UNDO` ou `REMINDER`), la portée
(`null` pour tous les chats ou un `MascotStage`) et le texte. Les modifications arrivent avec
la prochaine mise à jour. DataStore conserve uniquement les textes personnels et les identifiants
désactivés. Chaque tirage associe les phrases globales et celles du stade courant pour le même
moment. Sans phrase disponible, la bulle reprend l’accueil puis le volume et le rappel garde son titre.

Le marqueur `{nom}` reste intact dans le catalogue et les textes enregistrés. L’application le
remplace par le nom courant à l’affichage et à l’envoi du rappel. Le champ vide donne « Potichat ».
Les réactions durent 4 secondes après une prise et 3 secondes après une annulation. Les phrases
d’accueil alternent toutes les 30 secondes au premier plan ou au toucher du chat, sans répétition
immédiate si plusieurs textes sont disponibles.

### Écrans retenus

La maquette dans `docs/preview/` sert de référence. Android utilise Compose, les polices Nunito
et Fredoka et les illustrations locales dans `drawable-nodpi`. DataStore mémorise le style du
potichat (Photo par défaut, Roux, Gris ou Tux) indépendamment du mode clair ou sombre.
Quand l’application passe en arrière-plan (`ProcessLifecycleOwner`, événement `ON_STOP`),
`LauncherIcon.kt` synchronise le portrait du lanceur avec le dernier style enregistré. Désactiver
l’alias de lancement pendant l’utilisation peut fermer l’écran des réglages. Le widget et les
rappels ouvrent directement `MainActivity`.

Le bidon de « Seuils des chats » va du cactus à zéro jusqu’à la sirène au sommet.
Les quatre chats du milieu se déplacent par glissement vertical, entre 1 et 100 % de l’objectif.
`ThresholdScale` espace les portraits trop proches tout en laissant les points sur leurs vraies
graduations. Les boutons − et + règlent le seuil sélectionné, y compris celui de la sirène, qui peut
aller jusqu’à 150 %, avec un cran « > 100 % » pour conserver le passage au premier ml de
dépassement. Par défaut, les seuils suivent la spec. Le bilan de réussite reste lié à l’objectif.
`HydrationRepository` associe à chaque journée les seuils en vigueur à sa date. DataStore
conserve une entrée par date de modification, y compris pour un retour aux valeurs par défaut.

- **Onglets** : posés sur la mer du décor, au bas des trois écrans (`TabBar`, couleurs de `Landscape.tabs()`).
  La plage part de l’horizon et la mer est en bas. `Tide` porte sa hauteur, partagée par les onglets : au milieu
  des contenants sur l’accueil, au ras des onglets sur Stats et Réglages. `Sea` la dessine derrière les commandes
  de l’accueil, et par-dessus le contenu des autres pages, qui réservent `bottomInset`. « Décor vivant » coupé,
  la marée change sans animation. Décor coupé, pas de mer : la barre prend les couleurs du thème.
  `TabColorsTest` vérifie la lisibilité à chaque minute de chaque saison.
- **Accueil** avec décor marin, bulle, chat interactif, bidon gradué (100 % au sommet), total,
  trois contenants configurables, annulation et série. L’accueil reste fixe sous la barre d’état
  visible. La bulle, le total et le message de progression ont des hauteurs réservées pour
  stabiliser le bidon. L’application demande le portrait sur tous les onglets. La disposition
  large reste disponible si le système impose une fenêtre plus large que haute.
- **Stats** : calendrier du mois, chaque jour avec son potichat dans un anneau de progression. Toucher
  un jour affiche sa fiche dédiée : courbe cumulée de la journée, contenants bus, heure de chaque
  prise, objectif en vigueur ce jour-là. En tête, série, réussite et moyenne sur 30 jours ; en bas,
  le bilan du mois (jours à l'objectif, moyenne, meilleure série, jours par stade). Flèches pour changer de mois.
  Moyennes, réussite et stades incluent les jours actifs dès la première prise, aujourd’hui compris.
  La flamme et la série augmentent dès l’objectif atteint et se recalculent après annulation.
  Les jours vides interrompent les séries et la fenêtre de 30 jours reste calendaire.
  Les barres du bilan reprennent les couleurs des anneaux. Lorsqu’un même stade couvre des
  journées sous et au-dessus de l’objectif, les deux couleurs sont proportionnelles au nombre de jours.
- **Réglages** (l'onglet Objectifs, renommé) : un sommaire « Ton programme » avec l'objectif − / +
  sur place, puis une ligne illustrée par thème qui ouvre sa page.
  - Rappels propose « Intervalle » (par défaut, toutes les 2 h de 10 h à 18 h), « Heure » et « Prise » :
    dans la même plage, le rappel suit la dernière prise du délai choisi, puis se répète tant qu’elle n’a pas bu.
    On peut choisir les jours actifs, couper les rappels après une prise ou une fois l’objectif
    atteint, régler le son et la vibration dans Android, voir un aperçu et tester la notification.
    Le canal `reminders` demande une importance élevée et la vibration à sa création. L’écran
    relit les réglages effectifs du canal à chaque retour au premier plan. Le test utilise
    un identifiant distinct sur ce même canal et laisse l’alarme programmée intacte.
  - Ajout rapide : la quantité de chacun des trois contenants sur l’accueil et le widget.
  - Potichat et ambiance regroupe les quatre portraits, les seuils, le nom,
    les bulles d’encouragement, la vibration, les animations, le décor vivant et le thème clair, sombre ou système.
    « Décor vivant » (`AmbienceSettings.living`) anime `Scenery.kt` : vent, mer, guirlandes et visiteurs
    de saison ou de fête. Il est indépendant d’« Animations », qui ne concerne que le chat, la bulle et le
    bidon. Avec le décor classique, il ajoute les nuages ou les étoiles. La mer du bas bouge sur les trois
    onglets. Les titres de Stats et Réglages et le widget restent figés. Le dessin est limité à 30 images par seconde.
  - Widget propose des aperçus en 2×1 (format initial), 1×2 (chat en haut), 2×2 et 4×1.
    Si le lanceur réduit le widget à une seule case, le résumé ouvre l’application sans ajout rapide.
  - Données : corriger une journée, exporter et importer en CSV, sauvegarde Android, tout effacer.
  - À propos : version, nouveautés, licences. Les outils de test restent en bas, en debug seulement.

Reste à faire, à peu près par ordre d'impact :

1. **Réglages prévus mais pas encore faits** : sons,
   import d'une sauvegarde, tout effacer, correction d'une journée passée.
2. **Micro-interactions** : bulles qui remontent dans le bidon, rebond des boutons, son glouglou /
   miaou (`SoundPool`), coupés par les réglages Sons et Animations.
3. **Widget** : rafraîchissement pile à minuit.
4. **Tests de `HydrationRepository`** avec Room en mémoire (Robolectric), en particulier
   l'annulation et le passage de minuit.

### Questions produit ouvertes

- La spec demande un graphique en barres semaine / mois ; le calendrier retenu le remplace. À confirmer.
- Silence une fois l'objectif atteint : activé par défaut (choix provisoire ; avant, les rappels continuaient).
- Les rappels sont désactivés au premier lancement, à activer dans les réglages : faut-il les
  proposer dès l'ouverture ?
- Corriger une journée passée (depuis sa fiche dans Stats) : jusqu'où remonter, et avec quel écran ?
- Le nom du potichat sert-il ailleurs que dans les notifications et le résumé des réglages ?
