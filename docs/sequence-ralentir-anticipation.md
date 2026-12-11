# Diagramme de séquence – « Ralentir par anticipation » (Étape 7)

Ce diagramme illustre la communication entre deux trains et l'utilisation du `PlanHoraire` pour ajuster la vitesse avant qu'un conflit sur un canton ne survienne, évitant ainsi l'arrêt complet.

```mermaid
sequenceDiagram
    participant T2 as Train 2 (suiveur / approchant)
    participant PH as planHoraire : PlanHoraire
    participant R as reseau : Reseau
    participant T1 as Train 1 (occupant)
    participant C as cantonSuivant : Canton

    T2->>PH: getVitesseNominale()
    T2->>C: estLibre() / getOccupant()
    alt Canton suivant occupé par T1
        C-->>T2: occupant = T1
        T2->>T1: getDistanceRestanteCanton() / getVitesseEffective()
        T1-->>T2: tempsLiberationEstime
        T2->>PH: calculerVitesseAnticipee(distanceAvantCanton, tempsLiberationEstime)
        PH-->>T2: vitesseReduite (> 0)
        Note over T2: vitesseEffective = vitesseReduite<br/>enRalentissementAnticipe = true
    else Canton libre et aucun train lent devant
        T2->>PH: getVitesseNominale()
        Note over T2: vitesseEffective = vitesseNominale<br/>enRalentissementAnticipe = false
    end
```
