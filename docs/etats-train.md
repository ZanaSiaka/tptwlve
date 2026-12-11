# Diagramme d'états-transitions – `Train` (Étape 5)

Ce diagramme décrit le cycle de vie d'un `Train` exécuté dans son propre thread (`Runnable`).

```mermaid
stateDiagram-v2
    [*] --> Arrete

    Arrete --> EnMarche : demarrer() / run()

    state EnMarche {
        [*] --> Circulation
        Circulation --> EnAttenteCanton : entrée dans un nouveau canton occupé\n[cantonSuivant.reserver(this) -> wait()]
        EnAttenteCanton --> Circulation : canton libéré\n[notifyAll()]
        Circulation --> EnAttenteAiguillage : aiguillage non aligné
        EnAttenteAiguillage --> Circulation : aiguillage basculé
    }

    EnMarche --> Arrete : arreter() / InterruptedException\n[liberer(cantonActuel)]
```
