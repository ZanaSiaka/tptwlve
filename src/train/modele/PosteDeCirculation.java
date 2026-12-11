package train.modele;

import java.util.ArrayList;
import java.util.List;

/**
 * Poste de circulation : unique moniteur qui attribue les cantons aux trains.
 * <p>
 * Toutes les réservations passent par ce moniteur ({@code synchronized}). Un train qui ne
 * peut pas obtenir son itinéraire s'endort avec {@code wait()} ; chaque libération réveille
 * les trains en attente avec {@code notifyAll()}, qui re-vérifient alors leurs itinéraires.
 * Comme un itinéraire est réservé en une seule opération atomique, aucun train ne garde
 * une partie de chemin en attendant le reste.
 */
public class PosteDeCirculation {

    private static final int PROFONDEUR_MAX = 6;

    private final Reseau reseau;

    public PosteDeCirculation(Reseau reseau) {
        this.reseau = reseau;
    }

    // ------------------------------------------------------------------
    // Calcul des itinéraires possibles (lecture de la topologie)
    // ------------------------------------------------------------------

    /**
     * Liste les itinéraires possibles quand un train quitte {@code courant} par {@code sortie}.
     * La position actuelle de chaque aiguillage est proposée en premier.
     */
    public List<Itineraire> itinerairesDepuis(Troncon courant, PointConnexion sortie) {
        List<Itineraire> resultat = new ArrayList<>();
        if (courant == null || sortie == null) {
            return resultat;
        }
        Troncon suivant = sortie.getTronconConnecte();
        if (suivant == null) {
            return resultat;
        }
        PointConnexion entree = suivant.trouverPointConnexionPour(courant, sortie);
        if (entree == null) {
            return resultat;
        }
        explorer(suivant, entree, new Itineraire(), resultat, 0);
        return resultat;
    }

    private void explorer(Troncon troncon, PointConnexion entree, Itineraire partiel,
                          List<Itineraire> resultat, int profondeur) {
        Itineraire chemin = partiel.avec(troncon);
        if (!(troncon instanceof Aiguillage) || profondeur >= PROFONDEUR_MAX) {
            resultat.add(chemin);
            return;
        }
        Aiguillage aiguillage = (Aiguillage) troncon;
        List<PointConnexion> points = aiguillage.getPointsConnexion();
        int indexEntree = points.indexOf(entree);

        if (indexEntree == 0) {
            // Entrée par la pointe : le train peut choisir une des branches reliées.
            boolean trouve = false;
            for (int position : ordreDesPositions(aiguillage)) {
                PointConnexion branche = points.get(position + 1);
                Troncon apres = branche.getTronconConnecte();
                PointConnexion entreeApres = (apres == null) ? null : apres.trouverPointConnexionPour(aiguillage, branche);
                if (entreeApres == null) {
                    continue;
                }
                trouve = true;
                explorer(apres, entreeApres, chemin.avecPosition(aiguillage, position), resultat, profondeur + 1);
            }
            if (!trouve) {
                resultat.add(chemin.avecPosition(aiguillage, aiguillage.getPositionActive()));
            }
        } else if (indexEntree > 0) {
            // Entrée par le talon : l'aiguillage se positionne sur la branche d'arrivée.
            Itineraire avecPosition = chemin.avecPosition(aiguillage, indexEntree - 1);
            PointConnexion pointe = points.get(0);
            Troncon apres = pointe.getTronconConnecte();
            PointConnexion entreeApres = (apres == null) ? null : apres.trouverPointConnexionPour(aiguillage, pointe);
            if (entreeApres == null) {
                resultat.add(avecPosition);
            } else {
                explorer(apres, entreeApres, avecPosition, resultat, profondeur + 1);
            }
        }
    }

    private List<Integer> ordreDesPositions(Aiguillage aiguillage) {
        List<Integer> ordre = new ArrayList<>();
        ordre.add(aiguillage.getPositionActive());
        for (int i = 0; i < aiguillage.getNbEntrees(); i++) {
            if (i != aiguillage.getPositionActive()) {
                ordre.add(i);
            }
        }
        return ordre;
    }

    // ------------------------------------------------------------------
    // Réservations (section critique)
    // ------------------------------------------------------------------

    /** Réserve un canton seul (départ d'un train), en attendant s'il est occupé. */
    public synchronized void reserverCanton(Train train, Canton canton) throws InterruptedException {
        while (canton.getOccupant() != null && canton.getOccupant() != train) {
            wait();
        }
        canton.setOccupant(train);
    }

    public synchronized boolean estDisponible(Train train, Itineraire itineraire) {
        for (Canton c : itineraire.getCantons()) {
            Train occupant = c.getOccupant();
            if (occupant != null && occupant != train) {
                return false;
            }
        }
        return true;
    }

    /** Essaie de réserver le premier itinéraire libre, sans attendre. Retourne null si aucun ne l'est. */
    public synchronized Itineraire essayerReserver(Train train, List<Itineraire> options) {
        for (Itineraire it : options) {
            if (estDisponible(train, it)) {
                appliquer(train, it);
                return it;
            }
        }
        return null;
    }

    /** Réserve le premier itinéraire qui se libère, en attendant ({@code wait}) si nécessaire. */
    public synchronized Itineraire reserverPremierDisponible(Train train, List<Itineraire> options)
            throws InterruptedException {
        if (options.isEmpty()) {
            throw new IllegalArgumentException("Aucun itinéraire possible");
        }
        while (true) {
            Itineraire it = essayerReserver(train, options);
            if (it != null) {
                return it;
            }
            wait();
        }
    }

    private void appliquer(Train train, Itineraire itineraire) {
        for (Canton c : itineraire.getCantons()) {
            c.setOccupant(train);
        }
        List<Aiguillage> aiguillages = itineraire.getAiguillages();
        List<Integer> positions = itineraire.getPositions();
        for (int i = 0; i < aiguillages.size(); i++) {
            aiguillages.get(i).setPositionActive(positions.get(i));
        }
    }

    public synchronized void liberer(Train train, Canton canton) {
        if (canton != null && canton.getOccupant() == train) {
            canton.setOccupant(null);
            notifyAll();
        }
    }

    public synchronized void libererTout(Train train) {
        for (Canton c : reseau.getCantons()) {
            if (c.getOccupant() == train) {
                c.setOccupant(null);
            }
        }
        notifyAll();
    }

    /**
     * Bascule un aiguillage à la demande de l'utilisateur.
     * Refusé si un train l'occupe ou l'a réservé : on ne bouge pas une aiguille sous un train.
     */
    public synchronized boolean basculer(Aiguillage aiguillage) {
        Canton canton = aiguillage.getCanton();
        if (canton != null && canton.getOccupant() != null) {
            return false;
        }
        aiguillage.basculer();
        return true;
    }
}
