# Roadmap – Gestion concurrente de voies ferrées

Projet n° 12, cours UML/Java

Le projet avance en 8 étapes. Les trois paliers de l'énoncé sont atteints aux étapes 4 (base), 6 (intermédiaire) et 7 (avancé). À chaque étape, les diagrammes UML précèdent le code.

## Étape 1 : besoins

- [ ] Diagramme de cas d'utilisation
- [ ] Description textuelle des 3 cas principaux : construire le réseau, ajouter un train, lancer la simulation
- [ ] Maquette papier de l'interface

**Terminé quand** les 3 cas principaux sont décrits et la maquette les couvre.

## Étape 2 : conception

- [ ] Diagramme de classes
- [ ] Diagramme de paquetages : modèle, contrôle, vue
- [ ] Squelette Java et dépôt Git

**Terminé quand** le squelette compile et correspond au diagramme de classes.

## Étape 3 : éditeur de voies

- [ ] Diagramme de séquence « poser un tronçon »
- [ ] Tronçon droit, courbe (1/8 de cercle) et aiguillage 2x1
- [ ] Pose et connexion des tronçons à la souris
- [ ] Sauvegarde et chargement du réseau

**Terminé quand** on dessine une boucle fermée avec un aiguillage.

## Étape 4 : un train (palier de base)

- [ ] Diagramme d'états-transitions de l'aiguillage
- [ ] Train animé qui suit les voies et les aiguillages

**Terminé quand** un train circule sans erreur sur tout le réseau. Conserver cette version.

## Étape 5 : concurrence

- [ ] Diagramme d'états-transitions du train
- [ ] Diagramme de séquence « réserver un canton »
- [ ] Un thread par train
- [ ] Réservation des cantons avec `synchronized`, `wait` et `notifyAll`

Un canton regroupe toute la voie unique entre deux points de croisement. Un train le réserve en entier avant d'y entrer.

**Terminé quand**, face à face sur une voie unique, un train passe et l'autre attend.

## Étape 6 : réseau complet (palier intermédiaire)

- [ ] Diagramme d'activité « traverser une voie unique »
- [ ] Aiguillages 3x1 et 4x1
- [ ] Gares
- [ ] Garages de réparation

**Terminé quand** trois trains roulent en continu, sans collision ni blocage.

## Étape 7 : anticipation (palier avancé)

- [ ] Plan horaire de chaque train
- [ ] Diagramme de séquence « ralentir par anticipation »
- [ ] Communication entre les trains et ralentissement anticipé
- [ ] Visualisation graphique de l'anticipation

**Terminé quand** un train ralentit pour éviter un conflit, sans s'arrêter.

## Étape 8 : finalisation

- [ ] Diagrammes mis à jour selon le code final
- [ ] Tests : face à face, convergence vers un aiguillage, train rapide derrière un train lent
- [ ] Rapport
- [ ] Répétition de la démo

**Terminé quand** la démo se déroule sans erreur et que l'UML correspond au code.

## Répartition en binôme

Chacun réalise les diagrammes de ce qu'il code. L'étape 5 se fait à deux, car chacun doit savoir expliquer les threads à l'oral.

| Étapes | Personne A | Personne B |
| --- | --- | --- |
| 1 et 2 | Ensemble | Ensemble |
| 3 et 4 | Interface et éditeur | Modèle et déplacement du train |
| 5 | Ensemble | Ensemble |
| 6 | Aiguillages 3x1 et 4x1 | Gares et garages |
| 7 | Horaires | Anticipation |
| 8 | Ensemble | Ensemble |

## Priorités et pièges

En cas de retard, sauter l'étape 7 et stabiliser l'existant. La gestion des conflits (étape 5) ne se sacrifie jamais.

- **UML fait après coup :** les diagrammes doivent guider le code, pas en être générés.
- **Noms différents :** classes et méthodes portent le même nom dans l'UML et en Java.
- **Verrou par tronçon :** deux trains face à face se bloqueraient au milieu de la voie unique.
- **Threads et Swing :** les trains ne modifient jamais l'interface ; un `javax.swing.Timer` redessine.
