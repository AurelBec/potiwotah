# Passation

Où en est le travail, pour reprendre sur une autre machine (ou dans une nouvelle session Claude).
L'état du produit et la liste de ce qui reste à faire sont dans `docs/ARCHITECTURE.md`, section
« État actuel et suite » : ce fichier ne garde que ce qui n'y est pas. Mis à jour le 9 décembre 2026.

## Où on en est

- `main` contient les 3 écrans retenus (accueil, stats en calendrier, réglages en sommaire) et le
  schéma Room v2. CI verte, pré-release « Build de test 10 » publiée.
- **Jamais lancée sur un vrai téléphone ni sur un émulateur.** Première chose à faire : installer le
  Build de test 10 et noter ce qui cloche (rendu du bidon, calendrier, sous-pages des réglages,
  widget, rappels, export CSV).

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

- **Sans JDK ni SDK Android en local**, la CI sert de compilateur : pousser sur une branche, puis
  `gh workflow run ci.yml --ref <branche>` et `gh run watch`. Avec Android Studio installé,
  `./gradlew testDebugUnitTest lintDebug assembleRelease` fait la même vérification en local.
- **Changement de schéma Room** : monter la version et écrire la migration. Le JSON du schéma est
  produit par le build : la CI le publie dans l'artefact `room-schemas` et échoue tant qu'il n'est pas
  commité dans `app/schemas/` (`gh run download <run> -n room-schemas`).
- **Choix d'interface** : prototype HTML jetable d'abord (plusieurs variantes), puis l'implémentation
  de la variante choisie. Le prototype vit sur une branche à part, jamais sur `main`.
- Les pushes sur `main` ont été faits directement, avec l'accord de l'utilisateur, une fois la CI
  verte sur la branche.
