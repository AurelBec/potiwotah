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
| Navigation | Aucune lib : un état `Tab` + `NavigationBar` | 3 onglets, pas de pile d'écrans |
| Injection | `AppContainer` écrit à la main | Une dizaine d'objets, pas besoin de Hilt |
| Build | Gradle 9 (wrapper), AGP 9 (Kotlin intégré), KSP, catalogue `gradle/libs.versions.toml` | |
| CI / livraison | GitHub Actions → APK signé en artefact, GitHub Release sur tag `v*` | ([ADR 0002](adr/0002-apk-signe-par-la-ci.md)) |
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
 Reminders ────┘        └─► onChanged() ─► widget rafraîchi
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
  `todayProgress`, `lastIntakeTime`, `allIntakes`, `addIntake`, `undoLastIntake`, `setGoal`.
- Cache : la journée déduite de l'horloge, le passage de minuit sur les flux, l'objectif en vigueur
  chaque jour ([ADR 0003](adr/0003-prises-et-objectifs-dates.md)), et le rafraîchissement du widget
  après chaque écriture (`onChanged`). Un nouvel écran ou une nouvelle source de prises n'a rien à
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
les trois contenants de l’accueil. Son dessin et son aperçu utilisent `WidgetArt.kt`. Le niveau
d’eau est plafonné à 100 % et le pourcentage reste exact au-delà. Les zones de toucher du
lanceur sont calculées avec la même hauteur de rangée que les illustrations. La résolution
suit les dimensions du widget et la densité de l’écran, avec un plafond pour les bitmaps de Glance.

### Écrans retenus

La maquette dans `docs/preview/` sert de référence. Android utilise Compose, les polices Nunito
et Fredoka et les illustrations locales dans `drawable-nodpi`. Le style du chat (Cartoon par défaut
ou Photo) est mémorisé par DataStore indépendamment du mode clair ou sombre. Le style BD est
réservé à la maquette. L’icône du lanceur garde le portrait Cartoon avec le gobelet.

- **Accueil** avec décor marin, bulle, chat interactif, bidon gradué (100 % au sommet), total,
  trois contenants configurables, annulation et série. L’accueil reste fixe sous la barre d’état
  visible. Le décor occupe l’espace disponible et passe à gauche des commandes en paysage.
- **Stats** : calendrier du mois, chaque jour avec son potichat dans un anneau de progression. Toucher
  un jour affiche sa fiche dédiée : courbe cumulée de la journée, contenants bus, heure de chaque
  prise, objectif en vigueur ce jour-là. En tête, série, réussite et moyenne sur 30 jours ; en bas,
  le bilan du mois (jours à l'objectif, moyenne, meilleure série, jours par stade). Flèches pour changer de mois.
- **Réglages** (l'onglet Objectifs, renommé) : un sommaire « Ton programme » avec l'objectif − / +
  sur place, puis une ligne illustrée par thème qui ouvre sa page.
  - Rappels : interrupteur ; toutes les 2 h, heures choisies ou intervalle ; jours actifs ; silence
    une fois l'objectif atteint ; pas de rappel juste après une prise ; son et vibration (réglages
    Android du canal) ; aperçu de la notification.
  - Ajout rapide : la quantité de chacun des trois contenants sur l’accueil et le widget.
  - Potichat et ambiance regroupe le choix Photo ou Cartoon, le nom, les bulles d’encouragement,
    la vibration, les animations et le thème clair, sombre ou système.
  - Widget : format initial 2×2 redimensionnable, potichat affiché ou non.
  - Données : corriger une journée, exporter et importer en CSV, sauvegarde Android, tout effacer.
  - À propos : version, nouveautés, licences. Les outils de test restent en bas, en debug seulement.

Reste à faire, à peu près par ordre d'impact :

1. **Réglages prévus mais pas encore faits** : pelage du potichat (avec ses illustrations), sons,
   import d'une sauvegarde, tout effacer, correction d'une journée passée.
2. **Micro-interactions** : bulles qui remontent dans le bidon, rebond des boutons, son glouglou /
   miaou (`SoundPool`), coupés par les réglages Sons et Animations.
3. **Widget** : rafraîchissement pile à minuit.
4. **Tests de `HydrationRepository`** avec Room en mémoire (Robolectric), en particulier
   l'annulation et le passage de minuit.

### Questions produit ouvertes

- Stade sirène dès qu'on dépasse l'objectif, même de 50 ml (spec) : avec des gourdes de 500 ml,
  presque chaque jour réussi finit sirène. Passer le seuil à 110 % ?
- La spec demande un graphique en barres semaine / mois ; le calendrier retenu le remplace. À confirmer.
- Silence une fois l'objectif atteint : activé par défaut (choix provisoire ; avant, les rappels continuaient).
- Les rappels sont désactivés au premier lancement, à activer dans les réglages : faut-il les
  proposer dès l'ouverture ?
- Corriger une journée passée (depuis sa fiche dans Stats) : jusqu'où remonter, et avec quel écran ?
- Rappels : le mode « intervalle » vaut-il sa place ? Le nom du potichat sert-il ailleurs que dans
  les notifications ?
