# Rapport technique – Gestion concurrente de voies ferrées

## 1. Architecture générale (MVC)

Le projet est structuré en trois paquetages principaux conformes au [diagramme de conception](conception.md) :

- **`train.modele`** : modèle métier indépendant de l'interface graphique (`Reseau`, `Troncon`, `TronconDroit`, `TronconCourbe`, `Aiguillage`, `Gare`, `Garage`, `Canton`, `Train`, `PlanHoraire`, `PointConnexion`).
- **`train.controle`** : `ControleurReseau` (édition à la souris, aimantation, sauvegarde/chargement) et `ControleurSimulation` (gestion des threads de trains et du `javax.swing.Timer` de rafraîchissement).
- **`train.vue`** : `FenetrePrincipale`, `BarreOutils` et `PanneauReseau` (rendu Java2D en lecture seule du modèle).

## 2. Éditeur et géométrie du réseau

- Les tronçons droits, courbes (1/8 de cercle), aiguillages (2×1, 3×1, 4×1), gares et garages s'aimantent automatiquement sur les `PointConnexion` libres dans un rayon de 20 px.
- Le réseau complet peut être sauvegardé et rechargé au format texte UTF-8 (`sauvegarder` / `charger`).

## 3. Gestion de la concurrence

- Chaque `Train` s'exécute dans son propre thread (`Runnable`).
- `Reseau.construireCantonsAutomatiques()` regroupe par parcours en largeur (BFS) chaque voie unique entre deux aiguillages dans un même `Canton`.
- Un train réserve le canton suivant **avant** d'y entrer (`synchronized reserver(Train)` avec `wait()`) et libère le canton précédent **après** en être sorti (`synchronized liberer(Train)` avec `notifyAll()`).
- Les threads de trains ne manipulent jamais Swing : l'interface est redessinée périodiquement par un `javax.swing.Timer` (30 ms), et la lecture des coordonnées (`Train.getCoordonnees()`) utilise un verrou court `lockEtat` indépendant de l'attente sur les cantons.

## 4. Anticipation et plans horaires

- Chaque train dispose d'un `PlanHoraire` définissant sa vitesse nominale et sa vitesse minimale.
- Avant chaque pas de simulation (`evaluerAnticipation()`), le train vérifie si le canton suivant est occupé ou si un train plus lent circule devant lui, et réduit `vitesseEffective` proportionnellement pour éviter un arrêt complet.
- La vue affiche un halo ambre et la mention `(ralenti)` lorsqu'un train anticipe un conflit.

## 5. Validation

La classe [TestsValidation](../src/train/test/TestsValidation.java) vérifie les trois scénarios imposés :

1. **Face à face sur voie unique** : exclusion mutuelle sur le canton, les deux trains traversent tour à tour sans collision ni blocage.
2. **Convergence vers un aiguillage** : un train passe, le second attend le basculement puis traverse sans collision.
3. **Train rapide derrière un train lent** : le train rapide réduit sa vitesse par anticipation sans s'arrêter ni rattraper le train lent.
