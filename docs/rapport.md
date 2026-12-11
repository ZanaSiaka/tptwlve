# Rapport technique – Gestion concurrente de voies ferrées

## 1. Architecture générale (MVC)

Le projet est structuré en trois paquetages principaux conformes au [diagramme de conception](conception.md) :

- **`train.modele`** : modèle métier indépendant de l'interface (`Reseau`, `Troncon`, `TronconDroit`, `TronconCourbe`, `Aiguillage`, `Gare`, `Garage`, `PointConnexion`, `Canton`, `Itineraire`, `PosteDeCirculation`, `Train`, `PlanHoraire`, `Horloge`, `Journal`).
- **`train.controle`** : `ControleurReseau` (édition à la souris, aimantation, sauvegarde et chargement), `ControleurSimulation` (threads des trains, horloge, `javax.swing.Timer` de rafraîchissement) et `FabriqueReseau` (construction du réseau de démonstration et des réseaux de test).
- **`train.vue`** : `FenetrePrincipale`, `BarreOutils`, `PanneauReseau` (plan Java2D en lecture seule du modèle), `PanneauBord` (tableau de bord) et les composants de thème. Le plan reprend les conventions d'un TCO (tableau de contrôle optique) de poste d'aiguillage : voie libre grise, itinéraire tracé (réservé) en blanc, zone occupée en rouge, joints isolants entre cantons, signaux aux aiguillages et case de numéro pour chaque train.

## 2. Éditeur et géométrie du réseau

- Les tronçons droits, courbes (1/8 de cercle), aiguillages (2×1, 3×1, 4×1), gares et garages s'aimantent sur les `PointConnexion` libres dans un rayon de 20 px.
- Le réseau peut être sauvegardé et rechargé au format texte UTF-8 (`sauvegarder` / `charger`).
- Pendant la simulation, les voies ne sont plus modifiables (les cantons sont calculés au démarrage). On peut en revanche ajouter un train : son thread démarre aussitôt.

## 3. Gestion de la concurrence

- Chaque `Train` s'exécute dans son propre thread (`Runnable`).
- `Reseau.construireCantonsAutomatiques()` regroupe par parcours en largeur chaque voie unique entre deux aiguillages dans un `Canton`. **Chaque aiguillage forme son propre canton** : deux trains ne peuvent jamais se trouver sur le même aiguillage.
- Toutes les réservations passent par un moniteur unique, le `PosteDeCirculation` : méthodes `synchronized`, `wait()` pour attendre, `notifyAll()` à chaque libération.
- À la sortie de son canton, un train réserve **d'un seul coup** un `Itineraire` : les aiguillages à franchir et la voie qui suit. Il n'attend donc jamais arrêté sur un aiguillage. Cela supprime l'interblocage du face à face : chaque train attend sur sa propre voie, jamais à moitié engagé.
- Le train positionne lui-même les aiguillages qu'il a réservés. Arrivé par une branche (talon), il les franchit sans aide manuelle. Arrivé par la pointe, il choisit une branche libre, ce qui permet les croisements et les dépassements dans les évitements.
- L'utilisateur ne peut pas basculer un aiguillage réservé par un train.
- Les threads des trains ne manipulent jamais Swing : l'interface est redessinée par un `javax.swing.Timer` (16 ms). Les lectures de position utilisent un verrou court (`lockEtat`), distinct du moniteur du poste, et les listes du réseau sont des `CopyOnWriteArrayList`.

## 4. Anticipation et plans horaires

- Un `PlanHoraire` est **omnibus** (arrêt à toutes les gares), **direct** (aucun arrêt) ou **cadencé** (liste d'`Arret` avec heure de départ prévue, répétée à chaque période). Arrivé en avance, le train attend l'heure ; arrivé en retard, le retard est mesuré et affiché.
- À chaque pas, le train regarde 320 px devant lui. Si la voie est libre, il réserve son itinéraire à l'avance et garde sa vitesse. Si elle est occupée, il demande au train occupant quand il la libérera (`estimerTempsLiberation`), puis règle sa vitesse pour arriver juste après (`calculerVitesseAnticipee`), sans descendre sous sa vitesse minimale.
- L'usure d'un train augmente avec la distance parcourue. Au-delà de son seuil, il se dirige vers un garage, s'y arrête pour révision, puis repart.
- La vue trace un lien pointillé entre le train qui ralentit (ambre) ou attend (rouge) et le train qui le gêne. Elle montre aussi les cantons occupés et les itinéraires réservés à l'avance dans la couleur de chaque train.

## 5. Validation

La classe [TestsValidation](../src/train/test/TestsValidation.java) exécute quatre scénarios avec les vrais threads, en temps accéléré. Pendant chaque scénario, un surveillant vérifie en continu que deux trains ne sont jamais dans le même canton, aiguillages compris :

1. **Face à face sur voie unique** (entre deux évitements) : un train passe, l'autre attend, puis passe à son tour.
2. **Convergence vers un aiguillage** : les deux trains franchissent l'aiguillage l'un après l'autre, sans basculement manuel.
3. **Train rapide derrière un train lent** : le rapide ralentit par anticipation et n'est jamais à l'arrêt (vitesse minimale vérifiée).
4. **Réseau de démonstration** : trois trains roulent 90 s sans collision ni blocage de plus de 15 s, avec au moins un arrêt en gare, un passage au garage et un ralentissement anticipé.
