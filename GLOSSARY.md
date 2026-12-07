# Potiwotah

Une app Android kawaii pour suivre combien d'eau on boit dans la journée, avec un chat qui change
d'allure selon l'hydratation.

## Boire

**Prise** :
Une quantité d'eau bue et enregistrée à un instant donné.
_Avoid_ : verre, ajout, boisson, conso

**Contenant** :
Une quantité prédéfinie qu'on enregistre d'un geste : Petit verre (100 ml), Tasse (250 ml), Gourde (500 ml).
_Avoid_ : bouton, format, verre (quand on parle du contenant en général)

**Annulation** :
Le retrait de la dernière prise de la journée en cours ; les journées passées ne bougent jamais.
_Avoid_ : suppression, correction

## Journée

**Journée** :
Un jour calendaire local, de minuit à minuit, qui regroupe les prises faites ce jour-là.
_Avoid_ : jour de suivi, session

**Objectif** :
La quantité à boire dans une journée. Chaque journée est jugée avec l'objectif en vigueur ce jour-là.
_Avoid_ : cible, target, quota

**Progression** :
Le rapport entre le total des prises d'une journée et son objectif, en pourcentage.
_Avoid_ : niveau, score

**Objectif atteint** :
Une journée dont la progression est d'au moins 100 %.
_Avoid_ : jour réussi, validé

**Bidon** :
La jauge qui montre la progression de la journée en cours.
_Avoid_ : gourde (c'est un contenant), bocal, jauge

## Potichat

**Potichat** :
La mascotte : le chat dont l'allure reflète la progression de la journée.
_Avoid_ : mascotte, avatar, le chat (ambigu)

**Stade** :
L'allure du potichat pour une progression donnée : Cactus, Chameau, Pirate, Poisson, Champion, Sirène.
_Avoid_ : statut chat, niveau, humeur

**Encouragement** :
La bulle que le potichat affiche après chaque prise.
_Avoid_ : message, toast

## Statistiques

**Série** :
Le nombre de journées consécutives à objectif atteint, jusqu'à aujourd'hui si l'objectif y est déjà atteint, sinon jusqu'à hier.
_Avoid_ : streak, combo

**Taux de réussite** :
La part des journées terminées où l'objectif a été atteint.
_Avoid_ : score, pourcentage de réussite

## Rappels

**Rappel** :
Une notification « Bois de l'eau » envoyée à un horaire de rappel.
_Avoid_ : alerte, alarme (l'alarme est le mécanisme technique)

**Programme de rappels** :
L'ensemble des horaires de rappel actifs : le mode par défaut (10h, 12h, 14h, 16h, 18h) ou une liste personnalisée.
_Avoid_ : planning, réglages des notifs
