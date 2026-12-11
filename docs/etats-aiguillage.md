# Diagramme d'états-transitions – `Aiguillage` (Étapes 4 à 6)

Un aiguillage N×1 a une position par branche (`positionActive` de 0 à N-1). C'est aussi un canton
à lui seul : tant qu'un train l'a réservé, l'utilisateur ne peut plus le basculer
(`PosteDeCirculation.basculer()` renvoie `false`).

Le train qui réserve l'aiguillage le positionne lui-même :
- s'il arrive par la pointe, sur la branche qu'il a choisie ;
- s'il arrive par une branche (talon), sur cette branche.

```mermaid
stateDiagram-v2
    [*] --> Libre

    state Libre {
        [*] --> Position0
        Position0 --> Position1 : basculer() [utilisateur]
        Position1 --> Position0 : basculer() (2x1)
        Position1 --> Position2 : basculer() (3x1, 4x1)
        Position2 --> Position0 : basculer() (3x1)
    }

    Libre --> Verrouille : réservé par un train\n[setPositionActive(position de l'itinéraire)]
    Verrouille --> Verrouille : basculer() refusé
    Verrouille --> Libre : le train quitte l'aiguillage\n[liberer() + notifyAll()]
```
