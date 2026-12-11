# Conception UML – Gestion concurrente de voies ferrées (Version finale)

Ce document reflète l'architecture finale en paquetages et le diagramme de classes du projet, en correspondance exacte avec le code Java.

## Diagramme de paquetages

```mermaid
flowchart TB
    vue["train.vue\n(FenetrePrincipale, PanneauReseau, PanneauBord, BarreOutils,\nTheme, Icone, BoutonPlat, CurseurValeur)"]
    controle["train.controle\n(ControleurReseau, ControleurSimulation, FabriqueReseau, ModeOutil)"]
    modele["train.modele\n(Reseau, Troncon, Canton, Itineraire, PosteDeCirculation,\nTrain, PlanHoraire, Horloge, Journal, PointConnexion)"]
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
        -PosteDeCirculation poste
        -Horloge horloge
        -Journal journal
        +getPoste() PosteDeCirculation
        +getHorloge() Horloge
        +getJournal() Journal
        +ajouterTroncon(Troncon troncon) void
        +supprimerTroncon(Troncon troncon) void
        +vider() void
        +ajouterCanton(Canton canton) void
        +construireCantonsAutomatiques() void
        +ajouterTrain(Train train) void
        +supprimerTrain(Train train) void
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
        +estAiguillage() boolean
        +getLongueur() double
        +estLibre() boolean
        +getOccupant() Train
        ~setOccupant(Train train) void
    }

    class Itineraire {
        -List~Troncon~ troncons
        -List~Canton~ cantons
        -List~Aiguillage~ aiguillages
        -List~Integer~ positions
        +getCantons() List~Canton~
        +getGare() Gare
        +contientGarage() boolean
    }

    class PosteDeCirculation {
        -Reseau reseau
        +itinerairesDepuis(Troncon courant, PointConnexion sortie) List~Itineraire~
        +reserverCanton(Train train, Canton canton) void
        +estDisponible(Train train, Itineraire it) boolean
        +essayerReserver(Train train, List~Itineraire~ options) Itineraire
        +reserverPremierDisponible(Train train, List~Itineraire~ options) Itineraire
        +liberer(Train train, Canton canton) void
        +libererTout(Train train) void
        +basculer(Aiguillage aiguillage) boolean
    }

    class Horloge {
        -double temps
        -double facteur
        -boolean enPause
        +maintenant() double
        +demarrer() void
        +pause() void
        +reinitialiser() void
        +setFacteur(double facteur) void
    }

    class Journal {
        -Deque~String~ lignes
        +ajouter(double temps, String message) void
        +dernieres(int n) List~String~
        +vider() void
    }

    class PlanHoraire {
        -Type type
        -List~Arret~ arrets
        -double periode
        -double vitesseNominale
        -double vitesseMinimale
        -int indexProchainArret
        -int cycle
        +omnibus(double v)$ PlanHoraire
        +direct(double v)$ PlanHoraire
        +cadence(double v, double periode, Arret... arrets)$ PlanHoraire
        +getVitesseNominale() double
        +getVitesseMinimale() double
        +calculerVitesseAnticipee(double distanceAvantConflit, double tempsLiberationEstime) double
        +getProchainArret() Arret
        +doitSArreter(Gare gare) boolean
        +calculerDepart(Gare gare, double arrivee) double
        +validerDepart(double departEffectif) void
        +getDernierEcart() double
    }

    class Arret {
        -String gare
        -double dureeMinimale
        -double departPrevu
    }

    class Train {
        -String id
        -PlanHoraire planHoraire
        -Reseau reseau
        -Troncon tronconActuel
        -PointConnexion pointEntree
        -double avancement
        -double vitesseEffective
        -Etat etat
        -Train trainGenant
        -Canton cantonConvoite
        -double usure
        -double seuilUsure
        -boolean besoinReparation
        -boolean enMarche
        +run() void
        +arreter() void
        +avancer(double dt) void
        +estimerTempsLiberation(Canton canton) double
        +envoyerAuGarage() void
        +getEtat() Etat
        +getTrainGenant() Train
        +getCoordonnees() double[]
        +getVitesseEffective() double
        -calculerVitesseCible() double
        -franchirFinTroncon(Troncon courant, PointConnexion sortie) boolean
        -choisirOptions(List~Itineraire~ options) List~Itineraire~
        -marquerArret(Troncon t) void
    }

    class Etat {
        <<enumeration>>
        ARRETE
        EN_MARCHE
        RALENTI
        ATTENTE_SIGNAL
        A_QUAI
        EN_REPARATION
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
        +gererClic(double x, double y) String
        +basculer(Aiguillage aiguillage) String
        +chargerReseauDemo() void
        +sauvegarder(File fichier) void
        +charger(File fichier) void
    }

    class ControleurSimulation {
        -Reseau reseau
        -boolean enCours
        -Timer timerAffichage
        -Map threadsTrains
        +demarrer() void
        +lancerTrain(Train train) void
        +arreter() void
        +retirerTrain(Train train) void
        +reinitialiser() void
        +setFacteurTemps(double facteur) void
        +estEnCours() boolean
    }

    class FabriqueReseau {
        -Reseau reseau
        -double x
        -double y
        -double angle
        +droit(double longueur) TronconDroit
        +courbe(double rayon, double angleArc) TronconCourbe
        +gare(String nom, double longueur, int dureeArretMs) Gare
        +garage(double longueur, int dureeReparationMs) Garage
        +aiguillageSimple() Aiguillage
        +evitement(double longueur, Voie principale, Voie cotePlus, Voie coteMoins) Aiguillage[]
        +construireDemo(Reseau reseau)$ FabriqueReseau
    }

    class FenetrePrincipale {
        -Reseau reseau
        -ControleurReseau controleurReseau
        -ControleurSimulation controleurSimulation
        -PanneauReseau panneauReseau
        -PanneauBord panneauBord
        -BarreOutils barreOutils
    }

    class PanneauBord {
        -Reseau reseau
        -ControleurSimulation controleurSimulation
        -ControleurReseau controleurReseau
        +selectionnerTrain(Train train) void
        +rafraichir() void
    }

    class BarreOutils {
        -ControleurReseau controleurReseau
        -ControleurSimulation controleurSimulation
        -PanneauReseau panneauReseau
    }

    class PanneauReseau {
        -Reseau reseau
        -ControleurReseau controleurReseau
        -double echelle
        -double decalageX
        -double decalageY
        +rafraichir() void
        +ajusterVue() void
        +afficherMessage(String texte) void
        #paintComponent(Graphics g) void
    }

    Reseau "1" o-- "*" Troncon
    Reseau "1" o-- "*" Canton
    Reseau "1" o-- "*" Train
    Reseau "1" *-- "1" PosteDeCirculation
    Reseau "1" *-- "1" Horloge
    Reseau "1" *-- "1" Journal
    PosteDeCirculation ..> Itineraire : calcule
    PosteDeCirculation ..> Canton : attribue
    Itineraire "*" --> "*" Canton
    Canton "0..1" --> "0..1" Train : occupant
    Train --> Etat
    Train ..> PosteDeCirculation : réserve / libère
    Train ..> Train : estimerTempsLiberation()
    PlanHoraire "1" *-- "*" Arret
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
    ControleurReseau --> ControleurSimulation
    ControleurReseau ..> FabriqueReseau
    FabriqueReseau --> Reseau
    FenetrePrincipale --> Reseau
    FenetrePrincipale --> ControleurReseau
    FenetrePrincipale --> ControleurSimulation
    FenetrePrincipale *-- BarreOutils
    FenetrePrincipale *-- PanneauReseau
    FenetrePrincipale *-- PanneauBord
    PanneauBord --> Reseau
    PanneauBord --> ControleurSimulation
    BarreOutils --> ControleurReseau
    BarreOutils --> ControleurSimulation
    BarreOutils --> PanneauReseau
    PanneauReseau --> Reseau
    PanneauReseau --> ControleurReseau
```
