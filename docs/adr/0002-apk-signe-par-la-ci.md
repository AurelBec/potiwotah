# APK installé à la main, signé par la CI avec une clé unique

L'app est distribuée hors Play Store : la CI produit un APK release qu'on copie sur une clé USB.
Android n'accepte une mise à jour que si elle est signée avec **la même clé** que la version installée
et porte un `versionCode` **plus grand**. Sinon il faut désinstaller, ce qui efface l'historique.

On génère donc une clé release une seule fois (`scripts/setup-signing.sh`), on la stocke dans les
secrets GitHub Actions et dans le gestionnaire de mots de passe, et la CI signe chaque APK avec elle.
Le `versionCode` est le numéro de run de la CI, toujours croissant.

## Conséquences

- **Perdre la clé = perdre l'historique** au prochain changement d'APK. Elle est sauvegardée hors de GitHub.
- La clé debug, elle, est fixe et commitée (`app/debug.keystore`, mot de passe `android`) : elle ne
  protège rien, puisque la version debug est une app distincte (suffixe `.debug`), mais elle permet
  d'installer chaque build de test par-dessus le précédent. Sans les secrets de la vraie clé,
  l'APK release est signé avec elle : installable, mais à ne jamais donner à l'utilisatrice.
- Renommer le workflow `ci.yml` remet `github.run_number` à 1 : il faudrait alors décaler le
  `versionCode` (ex. `VERSION_CODE = 1000 + run_number`).
- Le build release n'est pas minifié (R8 désactivé) : la taille n'importe pas pour une installation
  par USB, et on évite un crash d'obfuscation qu'aucun test en CI ne détecterait.
- Les builds debug ont le suffixe `.debug` : ils s'installent à côté de la vraie app sans toucher à ses données.
