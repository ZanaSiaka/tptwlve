# Diagramme de séquence – « Poser un tronçon » (Étape 3)

Ce diagramme décrit l'interaction entre l'utilisateur, la vue (`PanneauReseau`), le contrôleur (`ControleurReseau`) et le modèle (`Reseau`, `Troncon`, `PointConnexion`) lors de la pose et de la connexion d'un tronçon à la souris.

```mermaid
sequenceDiagram
    actor Utilisateur
    participant Panneau as PanneauReseau
    participant Controleur as ControleurReseau
    participant Reseau as Reseau
    participant Troncon as nouveauTroncon : Troncon

    Utilisateur->>Panneau: mouseClicked(x, y)
    Panneau->>Controleur: gererClic(x, y)

    Controleur->>Reseau: trouverPointProche(x, y, RAYON_AIMANT)
    alt Point de connexion proche trouvé
        Reseau-->>Controleur: pointDepart : PointConnexion
        Note over Controleur: Aligne la position et l'angle<br/>sur pointDepart
    else Aucun point proche
        Reseau-->>Controleur: null
        Note over Controleur: Utilise (x, y) et l'angle courant
    end

    Controleur->>Troncon: new TronconDroit / TronconCourbe / Aiguillage(...)
    Controleur->>Reseau: ajouterTroncon(nouveauTroncon)

    loop Pour chaque PointConnexion p de nouveauTroncon
        Controleur->>Reseau: trouverPointProcheAutreTroncon(p, RAYON_AIMANT)
        opt Point cible trouvé (autre tronçon)
            Controleur->>Troncon: p.setTronconConnecte(autreTroncon)
            Controleur->>Reseau: pointCible.setTronconConnecte(nouveauTroncon)
        end
    end

    Controleur-->>Panneau: retour
    Panneau->>Panneau: rafraichir()
    Panneau-->>Utilisateur: Réseau redessiné avec le tronçon connecté
```
