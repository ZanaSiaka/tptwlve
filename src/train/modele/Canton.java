package train.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Regroupe une voie unique entre deux points de croisement.
 * Un train doit réserver le canton en entier avant d'y entrer.
 */
public class Canton {

    private final String id;
    private final List<Troncon> troncons;
    private Train occupant;

    public Canton(String id) {
        this.id = id;
        this.troncons = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public void ajouterTroncon(Troncon troncon) {
        if (troncon != null && !troncons.contains(troncon)) {
            troncons.add(troncon);
            troncon.setCanton(this);
        }
    }

    public List<Troncon> getTroncons() {
        return Collections.unmodifiableList(troncons);
    }

    public synchronized void reserver(Train train) throws InterruptedException {
        while (occupant != null && occupant != train) {
            wait();
        }
        occupant = train;
    }

    public synchronized void liberer(Train train) {
        if (occupant == train) {
            occupant = null;
            notifyAll();
        }
    }

    public synchronized boolean estLibre() {
        return occupant == null;
    }

    public synchronized Train getOccupant() {
        return occupant;
    }
}
