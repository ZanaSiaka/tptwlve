# Diagramme de séquence – « Réserver un canton » (Étape 5)

Ce diagramme illustre deux trains (`Train 1` et `Train 2`) arrivant face à face aux extrémités d'une même voie unique regroupée dans un `Canton`.

```mermaid
sequenceDiagram
    participant T1 as Thread Train 1
    participant C as canton : Canton
    participant T2 as Thread Train 2

    Note over C: occupant = null (libre)

    T1->>C: synchronized reserver(T1)
    C-->>T1: occupant = T1 (entrée autorisée)

    T2->>C: synchronized reserver(T2)
    Note over C,T2: occupant != null && occupant != T2
    C->>T2: wait() (T2 est suspendu sans bloquer Swing)

    Note over T1: T1 traverse toute la voie unique

    T1->>C: synchronized liberer(T1)
    Note over C: occupant = null
    C->>T2: notifyAll() (T2 se réveille)

    T2->>C: re-vérifie while (occupant != null)
    C-->>T2: occupant = T2 (T2 entre sur la voie unique)
```
