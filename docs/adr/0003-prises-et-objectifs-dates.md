# Prises et objectifs datés, pas de « reset » à minuit

La spec demande un « reset quotidien à minuit et la sauvegarde de l'objectif atteint ». Plutôt
qu'un compteur du jour remis à zéro par une tâche planifiée, on enregistre :

- chaque **prise** comme une ligne (instant, journée locale, quantité) ;
- chaque **changement d'objectif** avec la journée à partir de laquelle il s'applique.

La journée en cours se déduit de l'horloge : à minuit, les écrans passent d'eux-mêmes à une journée
vide. Chaque journée passée est jugée avec l'objectif en vigueur ce jour-là, donc relever son
objectif ne transforme pas rétroactivement les anciens Chat-Sirène en Chat-Champion.

## Options écartées

- **Compteur du jour + tâche à minuit** : une tâche planifiée peut ne pas s'exécuter (téléphone
  éteint, économie d'énergie), et le compteur serait alors faux toute la journée suivante.
- **Un seul objectif courant** : les statistiques passées changeraient à chaque modification de l'objectif.

## Conséquences

- La journée d'une prise est figée à l'enregistrement, dans le fuseau du téléphone : un voyage peut
  donner une journée un peu plus courte ou plus longue, c'est accepté.
- Le widget peut afficher l'ancienne journée jusqu'à 30 min après minuit (rafraîchissement périodique).
- Les journées d'avant le premier changement d'objectif gardent l'objectif par défaut (1500 ml). Aucune
  ligne ne l'enregistre : `DEFAULT_GOAL_ML` ne doit donc plus changer sans migration.
- Depuis la v3 du schéma (décembre 2026), chaque prise garde son décalage horaire : son heure ne change
  plus après un voyage. La migration donne aux prises plus anciennes celui du fuseau du téléphone.
- Depuis la v2 du schéma (décembre 2026), chaque prise garde aussi son contenant, pour la fiche du
  jour. La migration le retrouve d'après la quantité pour les prises plus anciennes (100, 250 ou
  500 ml) ; les autres restent sans contenant.
