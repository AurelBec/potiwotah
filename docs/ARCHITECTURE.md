# Architecture

Ce qu'il faut savoir pour faire évoluer Potiwotah. Le vocabulaire est dans [GLOSSARY.md](../GLOSSARY.md),
les décisions difficiles à défaire dans [adr/](adr/), le besoin dans [SPEC.md](SPEC.md).

## Stack

| Besoin | Choix | Pourquoi |
|---|---|---|
| Langage, UI | Kotlin, Jetpack Compose, Material 3 | Natif Android, animations fluides ([ADR 0001](adr/0001-kotlin-natif-compose-glance.md)) |
| Widget d'écran d'accueil | Jetpack Glance | Widget en Compose, actions sans ouvrir l'app |
| Données | Room (SQLite) | Agrégats par journée en SQL pour les stats |
| Réglages des rappels | DataStore Preferences | Quelques valeurs clé/valeur |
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
| `domain/` | Kotlin pur, sans Android : stades du potichat, contenants, historique d'objectifs, stats, programme de rappels, textes. Testé en JVM. |
| `data/` | Room (`HydrationDatabase`) et `HydrationRepository`, seul point d'accès aux prises et à l'objectif. |
| `reminders/` | `Reminders` (programme persisté, alarme, notification) et ses deux receivers. |
| `widget/` | Le widget Glance et son action « ajouter une prise ». |
| `ui/` | Un paquet par onglet (`home`, `stats`, `settings`), chacun avec son ViewModel, plus `theme` et `debug`. |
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
- Interface : `observeToday`, `observeDays`, `observeGoal`, `todayProgress`, `addIntake`,
  `undoLastIntake`, `setGoal`.
- Cache : la journée déduite de l'horloge, le passage de minuit sur les flux, l'objectif en vigueur
  chaque jour ([ADR 0003](adr/0003-prises-et-objectifs-dates.md)), et le rafraîchissement du widget
  après chaque écriture (`onChanged`). Un nouvel écran ou une nouvelle source de prises n'a rien à
  savoir de tout ça.

**`Reminders`**
- Interface : `schedule`, `updateSchedule`, `reschedule`, `onAlarm`, `canPostNotifications`.
- Cache : la persistance DataStore, l'alarme unique toujours posée sur le prochain rappel, le canal
  de notification, le texte selon le stade du potichat, la permission Android 13+.

Le **domaine** est le seam de test : toute règle métier (paliers, série, horaires) s'y écrit en
fonction pure et se teste sans Android. Une règle qui se glisse dans un ViewModel ou un écran
n'est plus testable.

## Vocabulaire → code

| Glossaire | Code |
|---|---|
| Prise | `IntakeEntity`, `addIntake` |
| Contenant | `Vessel` |
| Annulation | `undoLastIntake` |
| Journée, progression | `DayProgress` |
| Objectif | `GoalChange`, `GoalHistory` |
| Potichat, stade | `MascotStage` |
| Bidon | `Bidon` (composable) |
| Encouragement | `Encouragements` |
| Série, taux de réussite | `HydrationStats` |
| Rappel, programme de rappels | `Reminders`, `ReminderSchedule` |

## Règles

- **Les données de l'utilisatrice sont sacrées** : toute évolution du schéma Room passe par une
  migration, jamais par `fallbackToDestructiveMigration`. Les schémas exportés dans `app/schemas/`
  sont commités.
- Un APK publié doit pouvoir s'installer par-dessus le précédent : même clé, `versionCode` croissant
  ([ADR 0002](adr/0002-apk-signe-par-la-ci.md)).
- Textes de l'interface en français, directement dans le code ; le code lui-même est en anglais.

## État actuel et suite

Le squelette relie toutes les briques de bout en bout : 3 onglets, bidon animé, mascotte, widget 2×2
avec +250 / +500, rappels par défaut et personnalisés, stats sous forme de liste.

Reste à faire, à peu près par ordre d'impact :

1. **Illustrations du potichat** (6 stades) : remplacer les emojis par des vector drawables ou des
   animations Lottie, partagées entre l'app et le widget.
2. **Micro-interactions** : bulles qui remontent dans le bidon, rebond des boutons, son glouglou /
   miaou (`SoundPool`) avec un réglage pour le couper.
3. **Graphique semaine / mois** dans les stats (barres + ligne d'objectif), par exemple avec Vico.
4. **Widget** : mise en page 4×1 (`SizeMode.Responsive`), image du potichat, rafraîchissement pile à minuit.
5. **Tests de `HydrationRepository`** avec Room en mémoire (Robolectric), en particulier
   l'annulation et le passage de minuit.

### Questions produit ouvertes

- Envoyer quand même les rappels une fois l'objectif atteint ? (aujourd'hui : oui)
- Les rappels sont désactivés au premier lancement, à activer dans l'onglet Objectifs : faut-il les
  proposer dès l'ouverture ?
- L'annulation ne retire que la dernière prise du jour : faut-il pouvoir corriger une journée passée ?
