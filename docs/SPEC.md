# Spécifications fonctionnelles : app « Potiwotah »

Transcription de la spec d'origine (PDF). Les écarts et décisions prises depuis sont dans
[ARCHITECTURE.md](ARCHITECTURE.md) et [adr/](adr/).

## 1. Identité visuelle & direction artistique (obligatoire)

- **Thème principal** : univers *kawaii* autour des **chats** et de l'**eau** : palette bleu pastel,
  blanc, touches de menthe et de corail, petit chat mignon (Orange, Tux ou Tabby).
- **Micro-interactions** : animations fluides : verres qui se remplissent au clic, bulles qui remontent
  dans le bidon, etc. Si possible, bruit de glouglou ou miaou de chat.

## 2. Architecture de l'application : navigation en 3 onglets (obligatoire)

### Onglet 1 : Accueil

Écran principal, centré sur l'action rapide et le feedback visuel.

- **La mascotte évolutive (le potichat-mètre)** : illustration centrale qui change en temps réel
  selon le pourcentage de l'objectif quotidien atteint :
  - < 20 % : 🌵 **Chat-Cactus**, un peu sec, air grognon/assoiffé.
  - 20 % à 49 % : 🐪 **Chat-Chameau**, avec une petite bosse, en mode désert.
  - 50 % à 69 % : 🏴‍☠️ **Chat-Pirate**, bandeau sur l'œil, brandissant une bouteille d'eau à la place du rhum.
  - 70 % à 89 % : 🐟 **Chat-Poisson**, dans un bocal ou avec des nageoires.
  - 90 % à 100 % : 🥇 **Chat-Champion**, un chat normal tout fier avec une médaille d'or autour du cou.
  - \> 100 % (bonus) : 🧜‍♀️ **Chat-Sirène**, queue de poisson brillante, mode hydratation ultime.
- **Le bidon quotidien** : jauge visuelle type gourde graduée ou bocal qui se remplit progressivement
  avec une animation de vague/niveau d'eau, affichant la quantité actuelle vs l'objectif
  (ex. *1250 ml / 2000 ml*). Reset quotidien à minuit et sauvegarde de l'objectif atteint.
- **Boutons d'ajout rapide** : 3 boutons illustrés et mignons avec animation de remplissage au clic,
  et possibilité d'annuler en cas d'erreur :
  - 🥛 Petit verre : + 100 ml
  - ☕ Tasse : + 250 ml
  - 🧴 Gourde : + 500 ml
- **Messages d'encouragement** : à chaque ajout d'eau, petite bulle de dialogue du chat
  (ex. *« Glouglou validé ! Ton rein gauche te remercie. »*, *« Bientôt le stade de chat-sirène ! »*).

### Onglet 2 : Statistiques & historique

Permet de suivre sa régularité dans le temps.

- **Vue semaine / mois** : graphique en barres de la consommation quotidienne par rapport à la ligne d'objectif.
- **Indicateurs clés** :
  - moyenne quotidienne (en ml) ;
  - taux de réussite (% de jours où l'objectif a été atteint) ;
  - série en cours (*streak* : nombre de jours consécutifs à 100 % ou plus).
- **Historique détaillé** : liste ou calendrier des jours passés avec le « statut chat » atteint
  chaque jour (ex. lundi = Chat-Pirate, mardi = Chat-Sirène).

### Onglet 3 : Objectifs & rappels

Regroupe tous les paramètres de personnalisation.

- **Définition de l'objectif** : boutons − / + par paliers de 100 ml, ou slider, pour fixer
  l'objectif quotidien (par défaut : 1500 ml).
- **Gestion des notifications (« Bois de l'eau »)** :
  - switch général : activer / désactiver les rappels ;
  - mode par défaut : rappels automatiques toutes les 2 heures sur les horaires de bureau/pauses
    (10h, 12h, 14h, 16h, 18h) ;
  - mode personnalisé : liste d'heures précises configurables (ex. 10h30, 15h15), avec ajout et suppression ;
  - mode prise : rappel un certain temps après la dernière prise, répété tant qu'elle n'a pas bu ;
  - contenu des notifs : textes ludiques incarnés par le chat
    (ex. *« Miaou ! Ton chat-cactus commence à faner, bois un verre ! »*).

## 3. Le widget Android (écran d'accueil) : nice to have

Élément clé pour l'usage au quotidien, sans ouvrir l'app à chaque pause.

- **Format recommandé** : 2×2 ou 4×1 (redimensionnable).
- **Contenu affiché** :
  - l'illustration actuelle du chat (qui change en direct sur l'écran d'accueil) ;
  - le compteur actuel (ex. 750 / 2000 ml ou %) ;
  - 1 ou 2 boutons d'action directe (ex. + 250 ml et + 500 ml) pour enregistrer sa conso en 1 seconde
    sans déverrouiller/ouvrir l'app.

## Livraison

Un APK Android installable depuis une clé USB (pas de Play Store).
