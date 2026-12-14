# Passation

Où en est le travail, pour reprendre sur une autre machine (ou dans une nouvelle session Claude).
L'état du produit et la liste de ce qui reste à faire sont dans `docs/ARCHITECTURE.md`, section
« État actuel et suite » : ce fichier ne garde que ce qui n'y est pas. Mis à jour le 14 décembre 2026.

## Où on en est

- Dans Réglages → Potichat et ambiance, toucher chacun des quatre portraits (Photo, Roux, Gris, Tux).
  Vérifier la sélection sans flash gris, l’icône sur le lanceur et le même style après
  redémarrage, dans la fiche du jour et sur le widget.
  Tester les six stades via les outils debug, le toucher du chat, une prise, son annulation et le mode
  sans animations. Vérifier la lisibilité en mode sombre et avec les grandes polices.
- Le schéma Room reste en v2. DataStore mémorise le style (`cat_style`) et les seuils datés
  (`stage_thresholds_by_day`). L’ancien style `CARTOON` reprend la valeur de `cat_coat`.
  Le prochain enregistrement de l’ambiance supprime cette clé. Vérifier que la sirène à 110 % laisse le
  Chat-Champion à 1 500 ml pour un objectif de 1 500 ml, puis apparaît à 1 650 ml. Le bilan
  de la veille doit rester identique après enregistrement et après rétablissement des seuils.
- Les trois poses Cartoon (repos, clignement et réaction) sont des PNG issus des dessins SVG.
  Vérifier les bras turquoise de la sirène et le sourire du Chat-Chameau sur les trois pelages.
- Les rappels proposent « Intervalle » puis « Heure ». L'ancien mode `DEFAULT` reprend
  les horaires de 10 h à 18 h toutes les 2 h. Vérifier également la mise à jour depuis un
  intervalle personnalisé ou des heures choisies, sans réactiver les rappels coupés.

- Après les tests du build 14 sur Xiaomi, vérifier en portrait et en paysage que la barre d’état
  reste visible et que l’accueil tient sans défilement. Une prise met à jour la bulle et le total.
  Enchaîner les prises et annulations autour de 1 000 ml et de l’objectif. Le bidon doit garder
  sa taille et sa position, même quand les messages changent de longueur.
- Tester chaque icône avec un masque rond et un masque carré arrondi. Redimensionner le widget
  en 2×1, 1×2, 2×2 et 4×1. Vérifier les marges, les trois actions avec des volumes distincts
  et l’ouverture de l’app au toucher du pourcentage. En 1×1 seul le résumé reste visible.

## À décider ou nettoyer

- **Clé de signature pas encore créée** : aucun secret dans le repo, la CI signe la version release
  avec une clé jetable. À faire avant de donner l'app pour de bon : `./scripts/setup-signing.sh`
  (voir le README), puis sauvegarder le keystore hors de la machine.
- **PR Dependabot n° 1** (Kotlin 2.5.0) ouverte. Kotlin et le plugin Compose doivent garder la même
  version : vérifier que la PR monte bien les deux avant de la fusionner.
- **Branche `ecrans-retenus`** sur GitHub : déjà entièrement dans `main`, peut être supprimée.
- **Branche `prototype/ecrans`** : à garder, c'est l'archive du prototype HTML et des variantes écartées.
- Les questions produit ouvertes sont listées dans `docs/ARCHITECTURE.md`.

## Comment on travaille

- **Build local** sur le Mac (Intel, macOS 13), sans Android Studio : JDK Temurin 21 et SDK Android
  en ligne de commande dans `/usr/local/share/android-commandlinetools` (plateforme `android-37.2`,
  build-tools 37.0.0, platform-tools), pointé par `local.properties` (non commité).
  `./gradlew testDebugUnitTest lintDebug assembleRelease` fait la même vérification que la CI
  (environ 6 min la première fois). Sur une machine sans SDK, la CI sert de compilateur :
  pousser sur une branche, puis `gh workflow run ci.yml --ref <branche>` et `gh run watch`.
- **Changement de schéma Room** : monter la version et écrire la migration. Le build écrit le JSON du
  schéma dans `app/schemas/` : le commiter. La CI échoue tant qu'il ne l'est pas, et le publie dans
  l'artefact `room-schemas` (`gh run download <run> -n room-schemas`) pour une machine sans SDK.
- **Choix d'interface** : prototype HTML jetable d'abord (plusieurs variantes), puis l'implémentation
  de la variante choisie. Le prototype vit sur une branche à part, jamais sur `main`.
- Les pushes sur `main` ont été faits directement, avec l'accord de l'utilisateur, une fois la CI
  verte sur la branche.
