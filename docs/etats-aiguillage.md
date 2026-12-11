# Diagramme d'états-transitions – `Aiguillage` (Étape 4)

Ce diagramme décrit les états d'un aiguillage 2×1 (et sa généralisation $N \times 1$). L'aiguillage bascule entre ses positions via `basculer()` ou `setPositionActive(index)`.

```mermaid
stateDiagram-v2
    [*] --> BranchePrincipale : positionActive = 0

    BranchePrincipale --> BrancheDeviee : basculer() / setPositionActive(1)
    BrancheDeviee --> BranchePrincipale : basculer() / setPositionActive(0)

    state BranchePrincipale {
        [*] --> VoieDirecte
        VoieDirecte : Sortie commune (point 0) ↔ Branche 1
    }

    state BrancheDeviee {
        [*] --> VoieDeviee
        VoieDeviee : Sortie commune (point 0) ↔ Branche 2
    }
```
