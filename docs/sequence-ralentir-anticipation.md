# Diagramme de séquence – « Ralentir par anticipation » (Étape 7)

À chaque pas de temps, le train regarde la voie devant lui (`Train.PORTEE_ANTICIPATION`, 320 px).
S'il approche d'un canton qu'il n'a pas encore réservé, il demande l'itinéraire au poste de circulation.
Si la voie est occupée, il **interroge le train occupant** (communication entre trains) sur l'heure à laquelle
il libérera le canton, puis règle sa vitesse pour arriver juste après : il ralentit sans s'arrêter.

```mermaid
sequenceDiagram
    participant T2 as Train 2 (qui approche)
    participant P as poste : PosteDeCirculation
    participant T1 as Train 1 (occupant)
    participant PH as planHoraire : PlanHoraire

    T2->>T2: calculerApproche() : signal à distance d
    T2->>P: itinerairesDepuis(troncon, sortie)
    P-->>T2: options
    T2->>P: essayerReserver(T2, options)
    alt Voie libre
        P-->>T2: itinéraire réservé d'avance
        Note over T2: vitesse cible = vitesse nominale
    else Voie occupée par T1
        P-->>T2: null
        T2->>T1: estimerTempsLiberation(canton)
        T1-->>T2: t (distance restante / vitesse + arrêt en cours)
        T2->>PH: calculerVitesseAnticipee(d, t + marge)
        PH-->>T2: vitesse réduite, entre vMin et vNominale
        Note over T2: etat = RALENTI, trainGenant = T1<br/>la vue trace le lien T2 → T1
        Note over T2: au pas suivant, nouvel essai :<br/>dès que T1 libère, T2 réserve et réaccélère
    end
```
