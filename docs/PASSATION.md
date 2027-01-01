# Passation

Où en est le travail, pour reprendre sur une autre machine (ou dans une nouvelle session Claude).
L'état du produit et la liste de ce qui reste à faire sont dans `docs/ARCHITECTURE.md`, section
« État actuel et suite » : ce fichier ne garde que ce qui n'y est pas. Mis à jour le 28 décembre 2026.

## Où on en est

- Distribution publique depuis le 1er janvier 2027, voir README. Les neuf premières versions sont
  reprises à l’identique. Garder le workflow privé ci.yml pour la continuité du versionCode.
  Les versions suivantes ouvrent le site depuis À propos.

- Mer en bas (v1.4.0, remplace l’îlot de la v1.3.1), à vérifier sur téléphone. En debug,
  passer les « Ambiance » et les « Moment » sur les trois onglets : la mer passe derrière les contenants sur
  l’accueil et descend au ras des onglets ailleurs, sans saut. En bas de Stats et de Réglages, la dernière carte
  doit remonter au-dessus de la vague. Couper « Décor vivant » : la mer est figée. Couper « Décor de l’appli » :
  plus de mer en bas, barre aux couleurs du thème. Vérifier la fluidité, la navigation à trois boutons,
  la plus grande police et TalkBack. Le prototype est dans `docs/preview/plage-inversee/index.html`.

- « Décor vivant » du 27 décembre, à vérifier sur téléphone (rien n’a tourné sur un appareil).
  En debug, passer en revue chaque « Ambiance » à midi et la nuit : fluidité, rythme du vent,
  clignotement aléatoire de la guirlande, traîneau de Noël la nuit. Surveiller la batterie, accueil ouvert
  quelques minutes. Couper « Décor vivant » : le décor se fige, le chat et le bidon bougent encore.
  Couper « Animations » : l’inverse. Refaire les deux avec « Décor de l’appli » coupé.
  Après une mise à jour avec « Animations » déjà coupé, le décor doit rester figé.
  Le prototype est dans `docs/preview/ambiances-vivantes/index.html`.

- Ambiances du 26 décembre, à vérifier sur téléphone dans « Fêtes et saisons ». Essayer
  en debug les choix « Ambiance » et « Moment » sur l’accueil, les menus et le widget.
  Vérifier la continuité de la couleur du sol sous les commandes. Relancer, puis choisir
  « Revenir en direct », définir l’anniversaire aujourd’hui et couper le décor.
  Vérifier le retour au décor classique, les quatre formats du widget et la lisibilité
  de la barre d’état. Les trois interrupteurs sont indépendants. Les futurs accessoires
  liront `LocalAmbiences.current.cats` et, pour le widget, `AmbienceSettings.resolve(now).cats`.

- Sur l’accueil en style Photo, toucher le chat et ajouter une prise qui change son stade.
  Le nouveau chat doit jouer son geste une fois, même après plusieurs prises rapprochées.
  Comparer avec `docs/preview/gestes/index.html`, qui lit les mêmes planches que `PhotoGesture.kt`.
  Le champion ferme un œil quand le pouce est levé et la sirène salue deux fois.
  Couper « Gestes photo » dans « Potichat et ambiance » pour retrouver les mimiques de
  `PhotoFace.kt` (démo dans `docs/preview/chats-photo/index.html`). Vérifier que ce choix
  persiste après redémarrage. Couper « Animations » pour figer le chat et le bidon.

- Dans « Fêtes et saisons », essayer le troisième interrupteur « Phrases d’ambiance »
  en laissant le décor coupé. En debug, simuler l’été avec le Chat-Poisson, puis midi et
  l’après-midi pour les répliques M4 et M5. Dans l’éditeur, filtrer par stade et ambiance,
  créer une phrase avec `{nom}`, la déplacer vers une autre ambiance et relancer.
  Les anciennes phrases personnelles appartiennent à « Général ».

- Rappels en mode « Prise » : ajouter une prise depuis l’app puis depuis le widget, app fermée.
  Le « prochain » des Réglages doit suivre de 1 h 30, 2 h ou 3 h. Annuler doit le ramener à la prise
  précédente. Sans boire, le rappel doit se répéter. Vérifier que les trois modes tiennent sur la largeur.

- Corrections de l’audit du 25 décembre 2026, à vérifier sur le Pixel :
  - Installer par-dessus la version actuelle. L’historique et les heures des prises doivent être intacts
    (migration Room v3). Changer l’objectif ne doit plus modifier la série ni les stades passés.
  - Fermer l’app, ajouter une prise depuis le widget : il vibre et se met à jour.
  - Changer de chat puis exporter en CSV sans quitter l’app. L’export doit aboutir, puis l’icône
    changer au retour à l’accueil Android.
  - Enchaîner des prises et changer de stade : aucune phrase d’accueil entre deux réactions.
  - Changer le fuseau du téléphone sans fermer l’app : le prochain rappel et la journée suivent.
  - Laisser passer un rappel téléphone en veille : il arrive, même en retard, une seule fois.

- Créer une phrase d’accueil courte (« bloup bloup ») et toucher le chat après une phrase longue.
  Le texte doit apparaître directement au centre de la bulle, sans passer par le coin en haut à gauche.

- Depuis la v1.1.2, vérifier Photo à l’installation (icône, accueil et widget).
  Une mise à jour conserve le style enregistré et doit laisser une seule icône visible.

- En debug, remplir les 45 derniers jours puis vérifier la navigation entre les mois. Avec
  « Inclure tout le mois précédent », le bouton indique la durée étendue. Dans les deux cas,
  les prises du jour doivent rester intactes.

- Dans une fiche du jour, comparer 9 h, 9 h 45 et 11 h 15. Les noms des contenants
  doivent commencer au même endroit. Vérifier la pointe des chevrons grisés du calendrier.

- En clair et en sombre, vérifier le contraste des trois cartes de stats et des raccourcis
  Seuils et Phrases. Avec une grande taille de texte, les icônes de stats passent au-dessus
  des chiffres. Contrôler aussi les sélections et la lecture du graphique horaire.

- Vérifier le bilan mensuel avec deux jours Chat-Champion à 95 % et un à 100 %.
  La barre doit être bleue sur deux tiers puis verte. À 110 % avec les seuils par défaut,
  le Chat-Sirène doit avoir une barre violette comme son anneau.

- Avec deux jours réussis, atteindre l’objectif du jour depuis le widget. Vérifier 3 j sur la
  flamme et dans Stats. Annuler la prise et vérifier 2 j. Contrôler le passage de minuit.

- Dans le menu d’ambiance, vérifier les icônes règle et bulle, puis activer Vibration
  sur un téléphone. Comparer l’impulsion à l’activation, à la prise sur l’accueil et depuis
  le widget. Désactiver l’option et vérifier que l’app ne déclenche plus de vibration.

- Tester une phrase avec `{nom}`, renommer le chat et vérifier la bulle et le rappel de test.
  Enchaîner deux prises puis une annulation. Vérifier le retour à l’accueil après 3 secondes
  et le changement de phrase au toucher du chat, y compris avec les animations désactivées.

- Dans Widget, désactiver la tasse, puis les trois boutons. Vérifier l’aperçu, les zones tactiles,
  la persistance et la présence des trois contenants sur l’accueil.
- Avec le verre seul en 2×1 et 1×2, vérifier sur le lanceur que les trois marges visibles
  autour du bouton sont égales. Avec trois boutons, comparer leur espacement au bord extérieur.
- Dans Potichat et ambiance, vérifier l’ordre nom, style, seuils et phrases. Sur une phrase
  personnelle longue, tester le crayon et la poubelle sans déclencher la case à cocher.
- Vérifier qu’une prise de 950 ml le 14 suivie de quatre jours vides donne un seul jour actif
  et une moyenne de 950 ml le 19, pour le mois et les 30 derniers jours.
- Dans Potichat et ambiance → Phrases du potichat, tester une phrase globale et une par stade,
  le décochage, l’édition et la suppression après redémarrage. Seules les créations personnelles
  sont modifiables. Contrôler le rappel de test quand toutes les phrases sont décochées.

- Dans Réglages → À propos, vérifier que le bouton de téléchargement ouvre la dernière
  version stable GitHub avec un compte qui a accès au dépôt privé.
- Sur l’accueil, vérifier le soleil en mode clair et la lune en mode sombre. En mode Système,
  basculer le thème du téléphone. Tester avec et sans bulle pour vérifier l’espace au-dessus du bidon.
- Dans Réglages → Rappels, comparer le verre-chat de l’aperçu avec la notification envoyée
  par « Tester un rappel maintenant ». Vérifier l’importance élevée et la vibration sur une
  installation neuve. Sur une mise à jour, les choix du canal existant doivent être conservés.
  Les modifier via « Bannière, son et vibration » et vérifier leur actualisation au retour.
  Sur Xiaomi, vérifier également les notifications flottantes de la bonne variante de l’app.
- Sur le widget, toucher le pourcentage et les trois
  contenants pour vérifier que chaque action fonctionne sans rectangle gris.
- Dans Réglages → Potichat et ambiance, toucher chacun des quatre portraits (Photo, Roux, Gris, Tux).
  Vérifier que les réglages restent ouverts sans flash gris et que le chat change immédiatement.
  Revenir à l’accueil Android et vérifier que seule la dernière icône
  choisie apparaît sur le lanceur. Réouvrir depuis cette icône puis tester le widget et les rappels.
  Tester les six stades via les outils debug, le toucher du chat, une prise, son annulation et le mode
  sans animations. Vérifier la lisibilité en mode sombre et avec les grandes polices.
- Le schéma Room est en v3. DataStore mémorise le style (`cat_style`) et les seuils datés
  (`stage_thresholds_by_day`). L’ancien style `CARTOON` reprend la valeur de `cat_coat`.
  Le prochain enregistrement de l’ambiance supprime cette clé.
- Dans « Seuils des chats », rapprocher les quatre chats mobiles, vérifier les repères du bidon
  et les plages en ml. Tester les boutons − et +, l’annulation et l’enregistrement.
  Vérifier que la sirène à 110 % laisse le
  Chat-Champion à 1 500 ml pour un objectif de 1 500 ml, puis apparaît à 1 650 ml. Le bilan
  de la veille doit rester identique après enregistrement et après rétablissement des seuils.
- Les trois poses Cartoon (repos, clignement et réaction) sont des PNG issus des dessins SVG.
  Vérifier les bras turquoise de la sirène et le sourire du Chat-Chameau sur les trois pelages.
- Les rappels proposent « Intervalle » puis « Heure ». L'ancien mode `DEFAULT` reprend
  les horaires de 10 h à 18 h toutes les 2 h. Vérifier également la mise à jour depuis un
  intervalle personnalisé ou des heures choisies, sans réactiver les rappels coupés.

- Activer la rotation automatique du téléphone et l’incliner sur chaque onglet. L’application
  doit rester en portrait avec la barre d’état visible et l’accueil sans défilement. Revérifier
  le cas des grands écrans lors du passage à targetSdk 37, qui retire la dérogation Android 16.
  Enchaîner les prises et annulations autour de 1 000 ml et de l’objectif. Le bidon doit garder
  sa taille et sa position, même quand les messages changent de longueur.
- Tester chaque icône avec un masque rond et un masque carré arrondi. Redimensionner le widget
  en 2×1, 1×2, 2×2 et 4×1. Vérifier les marges, les trois actions avec des volumes distincts
  et l’ouverture de l’app au toucher du pourcentage. En 1×1 seul le résumé reste visible.

## À décider ou nettoyer

- **Signature depuis la v1.0.0** — Les secrets Actions du dépôt sont configurés. Conserver
  la clé existante (`~/.android-keys/potiwotah-release.jks`, alias `potiwotah`) et son mot de passe
  (Trousseau du Mac, service « Potiwotah Release »). Prévoir une sauvegarde chiffrée hors du Mac.
  Empreinte SHA-256 du certificat public à vérifier pour les mises à jour
  `bf2c55fa8ad3498a1bedd9b9dd734721f8f610f011be14e214b26af9b6d936d4`.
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
