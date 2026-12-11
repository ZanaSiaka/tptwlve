# Diagramme de séquence – « Réserver un canton » (Étape 5)

Deux trains arrivent face à face aux deux bouts d'une voie unique comprise entre deux évitements.
Chaque aiguillage est un canton à lui seul. Un train réserve d'un seul coup tout son **itinéraire** :
l'aiguillage à franchir **et** la voie unique qui suit. Il n'attend donc jamais arrêté sur un aiguillage,
et les deux trains ne peuvent pas se bloquer mutuellement.

Toutes les réservations passent par un moniteur unique, le `PosteDeCirculation` (`synchronized`, `wait`, `notifyAll`).

```mermaid
sequenceDiagram
    participant T1 as Thread Train 1
    participant P as poste : PosteDeCirculation
    participant VU as voieUnique : Canton
    participant T2 as Thread Train 2

    Note over VU: occupant = null (libre)

    T1->>P: itinerairesDepuis(tronconActuel, sortie)
    P-->>T1: [A1 + voieUnique]
    T1->>P: synchronized essayerReserver(T1, options)
    P->>VU: setOccupant(T1) (et aiguillage A1, positionné)
    P-->>T1: itinéraire réservé

    T2->>P: itinerairesDepuis(tronconActuel, sortie)
    P-->>T2: [A2 + voieUnique]
    T2->>P: synchronized essayerReserver(T2, options)
    P-->>T2: null (voieUnique occupée par T1)
    Note over T2: etat = ATTENTE_SIGNAL<br/>T2 reste sur sa voie d'évitement
    T2->>P: synchronized reserverPremierDisponible(T2, options)
    P->>T2: wait() (T2 dort, Swing n'est pas bloqué)

    Note over T1: T1 traverse la voie unique,<br/>réserve A2 + la voie d'évitement libre,<br/>puis quitte la voie unique
    T1->>P: synchronized liberer(T1, voieUnique)
    P->>VU: setOccupant(null)
    P->>T2: notifyAll() (T2 se réveille)

    T2->>P: re-vérifie ses itinéraires (boucle while)
    P->>VU: setOccupant(T2)
    P-->>T2: itinéraire réservé, T2 repart
```
