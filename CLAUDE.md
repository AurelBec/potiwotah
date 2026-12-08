# Potiwotah

App Android (Kotlin, Compose, Glance) pour une seule utilisatrice, installée par APK hors Play Store.
Le besoin est dans `docs/SPEC.md`. La carte du code, les modules et la suite du travail sont dans
`docs/ARCHITECTURE.md` : lis-le avant de toucher à la structure. Avant de nommer un concept, lis
`GLOSSARY.md` ; avant de revenir sur un choix de stack, de signature ou de modèle de données, lis
`docs/adr/`. Pour savoir où en est le travail en cours, lis `docs/PASSATION.md` et tiens-le à jour.

## Règles

- **Historique intouchable** : un changement de schéma Room = version + migration, et le JSON de
  `app/schemas/` commité. Jamais de migration destructive.
- **Règles métier dans `domain/`**, en Kotlin pur testé par `./gradlew testDebugUnitTest`.
  Les ViewModels, écrans et receivers ne font qu'appeler `HydrationRepository` et `Reminders`.
- **Toute écriture passe par `HydrationRepository`**, qui rafraîchit le widget : un nouvel écran n'appelle jamais le DAO.
- Versions dans `gradle/libs.versions.toml` uniquement. Kotlin et le plugin Compose gardent la même version.
- Interface en français, code et identifiants en anglais (table de correspondance dans `docs/ARCHITECTURE.md`).

## Vérifier

```bash
./gradlew testDebugUnitTest lintDebug assembleRelease
```

C'est ce que lance la CI (`.github/workflows/ci.yml`) ; un push sur `main` doit la garder verte.
