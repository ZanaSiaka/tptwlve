# Diagramme d'états-transitions – `Train` (Étapes 5 à 7)

Cycle de vie d'un `Train` exécuté dans son propre thread (`Runnable`). L'état courant est l'énumération
`Train.Etat`, lue par l'interface pour colorer le train.

```mermaid
stateDiagram-v2
    [*] --> ARRETE

    ARRETE --> EN_MARCHE_GLOBAL : run() [canton de départ réservé]

    state "En service" as EN_MARCHE_GLOBAL
    state EN_MARCHE_GLOBAL {
        [*] --> EN_MARCHE
        EN_MARCHE --> RALENTI : canton suivant occupé à moins de PORTEE_ANTICIPATION\n[essayerReserver() == null]
        RALENTI --> EN_MARCHE : itinéraire réservé à l'avance\n[essayerReserver() != null]
        RALENTI --> ATTENTE_SIGNAL : bout du canton atteint, voie toujours occupée\n[reserverPremierDisponible() -> wait()]
        EN_MARCHE --> ATTENTE_SIGNAL : bout du canton atteint sans itinéraire
        ATTENTE_SIGNAL --> EN_MARCHE : canton libéré\n[notifyAll()]
        EN_MARCHE --> A_QUAI : milieu d'une gare de son plan horaire\n[doitSArreter(gare)]
        A_QUAI --> EN_MARCHE : heure de départ atteinte\n[validerDepart()]
        EN_MARCHE --> EN_REPARATION : milieu d'un garage [besoinReparation]
        EN_REPARATION --> EN_MARCHE : révision terminée\n[usure = 0]
    }

    EN_MARCHE_GLOBAL --> ARRETE : arreter() / InterruptedException\n[libererTout(this)]
```
