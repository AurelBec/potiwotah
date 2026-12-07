# Potiwotah 💧🐱

Une petite app Android kawaii pour compter ses verres d'eau. Un potichat change d'allure selon
l'hydratation du jour (de Chat-Cactus à Chat-Sirène). Un widget d'écran d'accueil permet d'ajouter
un verre en un clic, et des rappels « Bois de l'eau » sont envoyés dans la journée.

- Besoin : [docs/SPEC.md](docs/SPEC.md)
- Architecture et stack : [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- Vocabulaire : [GLOSSARY.md](GLOSSARY.md) · Décisions : [docs/adr/](docs/adr/)

## Installer l'app sur le téléphone (clé USB)

1. Récupérer l'APK :
   - dernière version publiée : page **Releases** du repo ;
   - ou dernier build de `main` : onglet **Actions** → run le plus récent → artefact `potiwotah-apk` (zip).
2. Copier `potiwotah-x.y.z.apk` sur la clé USB, puis sur le téléphone (ou brancher la clé en OTG).
3. Sur le téléphone, ouvrir l'APK depuis l'app **Fichiers** et autoriser « Installer des applis
   inconnues » pour cette app quand Android le demande.
4. Pour le widget : appui long sur l'écran d'accueil → Widgets → Potiwotah.

Une nouvelle version s'installe par-dessus l'ancienne en gardant l'historique, à condition d'être
signée avec la clé de l'app (voir plus bas).

## Tester

L'artefact `potiwotah-debug-apk` de chaque run de CI contient la version debug. Elle s'installe à
côté de la vraie app (nom de paquet suffixé `.debug`) et ajoute en bas de l'onglet Objectifs un menu
**🛠 Outils de test** :

- **Remplir les 14 derniers jours** : historique de démo avec tous les stades du potichat et une
  série de 3 jours, pour vérifier les stats ;
- **Vider la journée** : repartir de zéro ;
- **Envoyer un rappel maintenant** : voir la notification tout de suite ;
- **Rappel via l'alarme dans 1 min** : tester le vrai circuit (alarme → notification), téléphone verrouillé.

Chaque run de CI signe l'APK debug avec une clé différente : désinstalle l'ancien avant d'installer
le nouveau.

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

Tant que les secrets de signature ne sont pas configurés, la CI signe avec une clé jetable : les
APK s'installent, mais aucun ne pourra être mis à jour par un autre. Pour créer la vraie clé et la
donner à la CI :

```bash
./scripts/setup-signing.sh
```

Le script demande un JDK (`keytool`) et `gh` connecté. **Sauvegarde le keystore et son mot de passe** :
sans eux, impossible de mettre l'app à jour sans perdre l'historique.

## Publier une version

```bash
git tag v1.0.0 && git push origin v1.0.0
```

La CI teste, construit l'APK signé et crée la Release GitHub avec l'APK attaché.
