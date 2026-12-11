# Diagramme d'activité – « Traverser une voie unique » (Étape 6)

Comportement d'un train qui arrive au bout de son canton, devant une voie unique, avec les arrêts
éventuels en gare (selon son plan horaire) ou au garage (quand son usure l'exige).

```mermaid
flowchart TD
    D(["Début : le train approche du bout de son canton"]) --> Opt["Lister les itinéraires possibles\n(itinerairesDepuis)"]
    Opt --> Filtre["Filtrer selon le train\ngarage si besoinReparation,\nsinon gare du prochain arrêt,\nsinon voie directe en premier"]
    Filtre --> Essai{"Un itinéraire est libre ?\n(essayerReserver)"}
    Essai -- "Oui" --> Reserve["Réserver d'un coup aiguillages + voie unique\net positionner les aiguillages"]
    Essai -- "Non, et le train est encore loin" --> Ralentir["Demander au train occupant son temps de libération\net ralentir (RALENTI)"] --> Essai
    Essai -- "Non, et le bout du canton est atteint" --> Wait["wait() dans le poste\n(ATTENTE_SIGNAL)"] --> Essai
    Reserve --> Entrer["Franchir l'aiguillage et entrer sur la voie unique"]
    Entrer --> LibPrec["Libérer le canton quitté\n(liberer + notifyAll)"]
    LibPrec --> Type{"Tronçon traversé ?"}
    Type -- "Gare du plan horaire" --> ArretGare["Arrêt à quai jusqu'à l'heure de départ\n(retard mesuré)"] --> Avancer
    Type -- "Garage et besoinReparation" --> Reparation["Révision\n(usure remise à zéro)"] --> Avancer
    Type -- "Autre" --> Avancer["Avancer jusqu'au bout du tronçon"]
    Avancer --> FinVoie{"Fin du canton ?"}
    FinVoie -- "Non" --> Type
    FinVoie -- "Oui" --> Fin(["Fin : on recommence au canton suivant"])
```
