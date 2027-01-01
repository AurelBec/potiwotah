# Potiwotah 💧🐱

Une petite app Android kawaii pour compter ses verres d'eau. Un potichat change d'allure selon
l'hydratation du jour (de Chat-Cactus à Chat-Sirène). Un widget d'écran d'accueil permet d'ajouter
un verre en un clic, et des rappels « Bois de l'eau » sont envoyés dans la journée.

- Besoin : [docs/SPEC.md](docs/SPEC.md)
- Architecture et stack : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Vocabulaire : [GLOSSARY.md](GLOSSARY.md) · Décisions : [docs/adr/](docs/adr/)

## Installer sur Android

Ouvrir [la page publique](https://aurelbec.github.io/potiwotah-releases/) sur le téléphone,
télécharger puis ouvrir l’APK. Autoriser l’installation depuis le navigateur si Android le demande.
Conserver l’application installée pour garder l’historique. Jusqu’à la v1.4.0 incluse, le bouton
de mise à jour pointe encore vers le dépôt privé.

Pour le widget, faire un appui long sur l’écran d’accueil et choisir Widgets → Potiwotah.

## Tester

Chaque push sur `main` publie une **pré-release « Build de test N »** (page Releases du repo) avec
l'APK debug. Elle s'installe à côté de la vraie app (« Potiwotah test », paquet suffixé `.debug`)
et **par-dessus le build de test précédent** en gardant ses données : la clé debug est fixe
(`app/debug.keystore`). Seules les 3 dernières pré-releases sont gardées.

Sur le téléphone, deux façons de récupérer un nouveau build :

- **Navigateur** connecté à GitHub : Releases → dernier « Build de test » → toucher l'APK → installer.
- **[Obtainium](https://github.com/ImranR98/Obtainium)** (installé depuis sa page GitHub ou F-Droid) :
  il suit les releases d'un repo et propose les mises à jour. Le repo étant privé, il lui faut un
  token GitHub en lecture seule : un *fine-grained token* limité à ce repo, permission *Contents: Read*.
  Ajouter l'app avec l'URL du repo, en activant l'option qui inclut les pré-releases.

La version debug ajoute en bas de l'onglet Réglages un menu **🛠 Outils de test** :

- **Remplir les 45 derniers jours** remplace les prises de ces journées jusqu’à hier et conserve
  celles d’aujourd’hui. Cocher **Inclure tout le mois précédent** complète le début du mois si besoin.
- **Vider la journée** : repartir de zéro ;
- **Envoyer un rappel maintenant** : voir la notification tout de suite ;
- **Rappel via l'alarme dans 1 min** : tester le vrai circuit (alarme → notification), téléphone verrouillé.

## Développer

Prérequis : Android Studio récent (il fournit le JDK). Ouvrir le dossier du repo, tout le reste se
télécharge au premier build.

```bash
./gradlew testDebugUnitTest      # tests du domaine
./gradlew assembleDebug          # APK debug (app « Potiwotah » avec le suffixe .debug)
./gradlew installDebug           # installe sur le téléphone branché en débogage USB
```

La version debug s'installe à côté de la vraie app sans toucher à ses données.

## Clé de signature (une seule fois)

La clé de production est configurée dans les secrets GitHub Actions depuis la v1.0.0.
Garder la même clé pour toutes les mises à jour. Pour rétablir les secrets de signature,
restaurer d'abord le keystore sauvegardé, puis indiquer son chemin dans l'assistant.

```bash
./scripts/setup-signing.sh
```

Le script demande un JDK (`keytool`) et `gh` connecté. **Sauvegarde le keystore et son mot de passe** :
sans eux, impossible de mettre l'app à jour sans perdre l'historique.

## Publier une version

Écrire les notes publiques dans `docs/releases/vX.Y.Z.md` en texte simple, sans liens privés.
À défaut, la CI fournit un court message d’installation. Après le push sur main, pousser
le tag correspondant, par exemple `git tag v1.4.1 && git push origin v1.4.1`.

La CI signe uniquement sur tag. Le secret `DISTRIBUTION_SSH_KEY` est une clé de déploiement
en écriture limitée à [potiwotah-releases](https://github.com/AurelBec/potiwotah-releases).
Dans un clone indépendant de ce dépôt, `scripts/publish-stable.sh` envoie l’APK et les notes
sur une branche temporaire `incoming/vX.Y.Z`. Le workflow public vérifie la signature, le paquet
et la version, crée la release sur main puis retire la branche. La CI privée vérifie le fichier
téléchargé avant d’actualiser `versions.json` sur le site. En cas d’échec, consulter aussi
les Actions du dépôt public. Ne jamais remplacer un APK déjà publié.

Aucun APK ne passe par le stockage des artefacts Actions. Les rapports et schémas sont
disponibles trois jours en cas d’échec. Les anciennes releases privées restent archivées.

## Vérification des mises à jour

Depuis la 1.4.3, la version stable lit à l’ouverture le premier numéro de build (`versionCode`) de
[versions.json](https://aurelbec.github.io/potiwotah-releases/versions.json) sur GitHub Pages.
L’APK doit déjà être disponible sur le site. Un numéro de build strictement supérieur déclenche
une pastille sur Réglages, À propos et le bouton de mise à jour. La vérification utilise
la permission Internet sans envoyer de données de suivi d’eau. Les builds de développement
ignorent cette vérification. Le téléchargement reste manuel.
