# Potiwotah 💧

Un verre, une tasse, une gourde… Enregistre ce que tu bois en un geste, depuis l’appli ou son widget. Ton poticha se transforme au fil de la journée, du cactus à la sirène. Tu choisis son nom, son pelage, ton objectif et les heures où il te rappelle de boire.

**[Télécharger Potiwotah](https://aurelbec.github.io/potiwotah/)** · [Les aventures des potichas](https://aurelbec.github.io/potiwotah/#aventures) · [Dernier APK stable sur GitHub](https://github.com/AurelBec/potiwotah/releases/latest)

<p>
  <img width="31%" src="site/captures/v1.4.4/accueil.png" alt="Accueil avec le pirate et les trois boutons pour ajouter une prise">
  <img width="31%" src="site/captures/v1.4.4/calendrier.png" alt="Calendrier des prises et bilan du mois">
  <img width="31%" src="site/captures/v1.4.4/reglages.png" alt="Réglages de l’objectif, des rappels et du widget">
</p>

## Installer ou mettre à jour

1. Sur ton téléphone Android, ouvre la page de téléchargement et touche **Télécharger APK**.
2. Ouvre le fichier téléchargé. Android peut te demander d’autoriser l’installation depuis ton navigateur.
3. Si Potiwotah est déjà installé, choisis **Mettre à jour** sans le désinstaller pour garder ton historique.

Pour ajouter le widget, fais un appui long sur l’écran d’accueil, puis choisis **Widgets → Potiwotah**.

### Tu viens d’une ancienne version ?

La [version de transition 1.4.4](https://aurelbec.github.io/potiwotah-releases/) reste disponible à l’ancienne adresse. Elle permet de rejoindre la nouvelle page depuis **Réglages → À propos**.

### Tes données

L’historique et les réglages restent sur ton téléphone. Tu peux exporter les prises au format CSV dans **Réglages → Données**. À l’ouverture, l’appli consulte la liste des versions sur GitHub Pages. Une pastille rouge indique une mise à jour disponible. Tu décides quand télécharger l’APK. Le suivi fonctionne aussi hors ligne.

## Développer

Le projet utilise Kotlin, Jetpack Compose, Glance, Room et DataStore. Ouvre le dépôt dans Android Studio avec le SDK Android et un JDK 21, puis utilise le wrapper Gradle fourni.

```bash
./gradlew testDebugUnitTest lintDebug
./gradlew assembleDebug
./gradlew installDebug
```

**Potiwotah test** s’installe à côté de la version stable et conserve ses propres données. Dans **Réglages → Outils de test**, tu peux remplir le calendrier, simuler une fête et vérifier les rappels. La clé debug est publique. Utilise uniquement les APK stables pour l’usage quotidien.

[Architecture](docs/ARCHITECTURE.md) · [Spécification](docs/SPEC.md) · [Vocabulaire](GLOSSARY.md) · [Décisions techniques](docs/adr/)

## Publier

- Un push sur `main` lance les tests et publie une préversion debug. Les trois dernières sont conservées.
- Pour une version stable, ajoute les notes dans `docs/releases/vX.Y.Z.md`, pousse le commit sur `main`, puis le tag correspondant. La CI vérifie la signature, le paquet et le numéro de build avant de publier l’APK.
- Le workflow **Captures Android** illustre chaque version sur un émulateur. **Site Potiwotah** déploie uniquement [site/](site/) via GitHub Pages. Les deux workflows peuvent être relancés depuis Actions.

Conserve le nom du workflow `ci.yml` pour la continuité du numéro de build. Pour rétablir les secrets de signature, restaure la clé de production sauvegardée avant de lancer `./scripts/setup-signing.sh`. Une nouvelle clé empêcherait la mise à jour des installations existantes.
