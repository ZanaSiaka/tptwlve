# Conception UML – Gestion concurrente de voies ferrées (Version finale)

Ce document reflète l'architecture finale en paquetages et le diagramme de classes du projet, en correspondance exacte avec le code Java.

## Diagramme de paquetages

```mermaid
flowchart TB
    vue["train.vue\n(FenetrePrincipale, PanneauReseau, BarreOutils)"]
    controle["train.controle\n(ControleurReseau, ControleurSimulation, ModeOutil)"]
    modele["train.modele\n(Reseau, Troncon, Canton, Train, PlanHoraire, PointConnexion)"]
    test["train.test\n(TestsValidation)"]

    vue --> controle
    vue -.->|"lecture seule pour affichage"| modele
    controle --> modele
    test --> modele
    test --> controle
```

## Diagramme de classes

```mermaid
classDiagram
    direction TB

    class Reseau {
        -List~Troncon~ troncons
        -List~Canton~ cantons
        -List~Train~ trains
        +ajouterTroncon(Troncon troncon) void
        +supprimerTroncon(Troncon troncon) void
        +vider() void
        +ajouterCanton(Canton canton) void
        +construireCantonsAutomatiques() void
        +ajouterTrain(Train train) void
        +trouverPointProche(double x, double y, double rayon) PointConnexion
        +connecterTroncon(Troncon nouveau, double rayon) void
        +getTroncons() List~Troncon~
        +getCantons() List~Canton~
        +getTrains() List~Train~
    }

    class PointConnexion {
        -double x
        -double y
        -double angle
        -Troncon tronconConnecte
        +getX() double
        +getY() double
        +getAngle() double
        +estProcheDe(double px, double py, double rayon) boolean
        +getTronconConnecte() Troncon
        +setTronconConnecte(Troncon troncon) void
    }

    class Troncon {
        <<abstract>>
        #String id
        #List~PointConnexion~ pointsConnexion
        #Canton canton
        +getId() String
        +getPointsConnexion() List~PointConnexion~
        +getCanton() Canton
        +setCanton(Canton canton) void
        +getLongueur()* double
        +getTronconSuivant(Troncon provenance)* Troncon
        +getPointSortie(PointConnexion entree) PointConnexion
        +trouverPointConnexionPour(Troncon voisin, PointConnexion reference) PointConnexion
        +getCoordonnees(double avancement, PointConnexion entree, PointConnexion sortie) double[]
    }

    class TronconDroit {
        -double x1
        -double y1
        -double angle
        -double longueur
        +getX1() double
        +getY1() double
        +getAngle() double
        +getLongueur() double
        +getTronconSuivant(Troncon provenance) Troncon
    }

    class TronconCourbe {
        -double x1
        -double y1
        -double angleDepart
        -double rayon
        -double angleArc
        -double centreX
        -double centreY
        +getLongueur() double
        +getTronconSuivant(Troncon provenance) Troncon
        +getCoordonnees(double avancement, PointConnexion entree, PointConnexion sortie) double[]
    }

    class Aiguillage {
        -int nbEntrees
        -int positionActive
        -double longueur
        -double angleDeviation
        +basculer() void
        +getPositionActive() int
        +setPositionActive(int index) void
        +getPointSortie(PointConnexion entree) PointConnexion
        +getLongueur() double
        +getTronconSuivant(Troncon provenance) Troncon
    }

    class Gare {
        -String nom
        -int dureeArretMs
        +getNom() String
        +getDureeArretMs() int
    }

    class Garage {
        -int capacite
        -int dureeReparationMs
        +getCapacite() int
        +getDureeReparationMs() int
    }

    class Canton {
        -String id
        -List~Troncon~ troncons
        -Train occupant
        +ajouterTroncon(Troncon troncon) void
        +reserver(Train train) void
        +liberer(Train train) void
        +estLibre() boolean
        +getOccupant() Train
    }

    class PlanHoraire {
        -double vitesseNominale
        -double vitesseMinimale
        +getVitesseNominale() double
        +getVitesseMinimale() double
        +calculerVitesseAnticipee(double distanceAvantConflit, double tempsLiberationEstime) double
    }

    class Train {
        -String id
        -PlanHoraire planHoraire
        -double vitesseEffective
        -Troncon tronconActuel
        -PointConnexion pointEntree
        -double avancement
        -boolean enMarche
        -boolean enAttenteCanton
        -boolean enRalentissementAnticipe
        -Reseau reseau
        +demarrer() void
        +arreter() void
        +evaluerAnticipation() void
        +avancer(double dt) void
        +run() void
        +getCoordonnees() double[]
        +getVitesseEffective() double
        +estEnAttenteCanton() boolean
        +estEnRalentissementAnticipe() boolean
    }

    class ModeOutil {
        <<enumeration>>
        SELECTION
        TRONCON_DROIT
        TRONCON_COURBE
        AIGUILLAGE_2X1
        AIGUILLAGE_3X1
        AIGUILLAGE_4X1
        GARE
        GARAGE
        TRAIN
        SUPPRIMER
    }

    class ControleurReseau {
        -Reseau reseau
        -ModeOutil outilActif
        -double angleCourant
        -int sensCourbe
        +setOutilActif(ModeOutil outil) void
        +getOutilActif() ModeOutil
        +pivoter(int pas) void
        +inverserSensCourbe() void
        +calculerApercu(double x, double y) Troncon
        +gererClic(double x, double y) void
        +sauvegarder(File fichier) void
        +charger(File fichier) void
    }

    class ControleurSimulation {
        -Reseau reseau
        -boolean enCours
        -Timer timerAffichage
        +demarrer() void
        +arreter() void
        +estEnCours() boolean
    }

    class FenetrePrincipale {
        -Reseau reseau
        -ControleurReseau controleurReseau
        -ControleurSimulation controleurSimulation
        -PanneauReseau panneauReseau
        -BarreOutils barreOutils
    }

    class BarreOutils {
        -ControleurReseau controleurReseau
        -ControleurSimulation controleurSimulation
        -PanneauReseau panneauReseau
    }

    class PanneauReseau {
        -Reseau reseau
        -ControleurReseau controleurReseau
        +rafraichir() void
        #paintComponent(Graphics g) void
    }

    Reseau "1" o-- "*" Troncon
    Reseau "1" o-- "*" Canton
    Reseau "1" o-- "*" Train
    Troncon "1" *-- "*" PointConnexion
    Troncon "*" --> "0..1" Canton
    Troncon <|-- TronconDroit
    Troncon <|-- TronconCourbe
    Troncon <|-- Aiguillage
    TronconDroit <|-- Gare
    TronconDroit <|-- Garage
    Train "1" *-- "1" PlanHoraire
    Train "*" --> "1" Reseau
    Train "*" --> "0..1" Troncon

    ControleurReseau --> Reseau
    ControleurReseau --> ModeOutil
    ControleurSimulation --> Reseau
    FenetrePrincipale --> Reseau
    FenetrePrincipale --> ControleurReseau
    FenetrePrincipale --> ControleurSimulation
    FenetrePrincipale *-- BarreOutils
    FenetrePrincipale *-- PanneauReseau
    BarreOutils --> ControleurReseau
    BarreOutils --> ControleurSimulation
    BarreOutils --> PanneauReseau
    PanneauReseau --> Reseau
    PanneauReseau --> ControleurReseau
```
