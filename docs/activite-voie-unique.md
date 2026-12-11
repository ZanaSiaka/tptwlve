# Diagramme d'activité – « Traverser une voie unique » (Étape 6)

Ce diagramme décrit le comportement d'un train lorsqu'il aborde une voie unique (regroupée dans un `Canton`), incluant l'arrêt éventuel en gare ou au garage de réparation.

```mermaid
flowchart TD
    D(["Début : train approche de la voie unique"]) --> Aig{"Aiguillage d'entrée\naligné ?"}
    Aig -- "Non" --> AttAig["Attendre le basculement\nde l'aiguillage"] --> Aig
    Aig -- "Oui" --> Res["Appeler cantonSuivant.reserver(this)"]
    Res --> Libre{"Canton libre ?"}
    Libre -- "Non" --> Wait["wait() : train en attente"] --> Libre
    Libre -- "Oui" --> Entrer["Entrer sur la voie unique\n(occupant = this)"]
    Entrer --> LibPrec["Libérer le canton précédent\n(liberer + notifyAll)"]
    LibPrec --> Type{"Type de tronçon ?"}
    Type -- "Gare" --> ArretGare["Arrêt voyageurs\n(dureeArretMs)"] --> Avancer
    Type -- "Garage" --> Reparation["Pause maintenance\n(réparation)"] --> Avancer
    Type -- "Voie standard" --> Avancer["Avancer jusqu'au bout\ndu tronçon"]
    Avancer --> FinVoie{"Fin de la\nvoie unique ?"}
    FinVoie -- "Non" --> Type
    FinVoie -- "Oui" --> Sortie["Sortir de la voie unique\nliberer(this) + notifyAll()"]
    Sortie --> Fin(["Fin"])
```
