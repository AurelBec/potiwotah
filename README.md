# Potiwotah 💧🐱

Une petite app Android kawaii pour compter ses verres d'eau. Un potichat change d'allure selon
l'hydratation du jour (de Chat-Cactus à Chat-Sirène). Un widget d'écran d'accueil permet d'ajouter
un verre en un clic, et des rappels « Bois de l'eau » sont envoyés dans la journée.

- Besoin : [docs/SPEC.md](docs/SPEC.md)
- Architecture et stack : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Vocabulaire : [GLOSSARY.md](GLOSSARY.md) · Décisions : [docs/adr/](docs/adr/)

## Installer l'app sur le téléphone (clé USB)

1. Récupérer l'APK :
   - [dernière version stable](https://github.com/AurelBec/potiwotah/releases/latest), aussi accessible via **Réglages → À propos** depuis la v1.0.1 ;
   - ou dernier build de `main` : onglet **Actions** → run le plus récent → artefact `potiwotah-apk` (zip).
2. Copier `potiwotah-x.y.z.apk` sur la clé USB, puis sur le téléphone (ou brancher la clé en OTG).
3. Sur le téléphone, ouvrir l'APK depuis l'app **Fichiers** et autoriser « Installer des applis
   inconnues » pour cette app quand Android le demande.
4. Pour le widget : appui long sur l'écran d'accueil → Widgets → Potiwotah.

Une nouvelle version s'installe par-dessus l'ancienne en gardant l'historique, à condition d'être
signée avec la clé de l'app (voir plus bas).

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

```bash
git tag v1.0.2 && git push origin v1.0.2
```

La CI teste, construit l'APK signé et crée la Release GitHub avec l'APK attaché.
