package train.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Zone de voie qu'un seul train peut occuper à la fois.
 * <p>
 * Deux sortes de cantons existent :
 * <ul>
 * <li>un canton de voie regroupe toute la voie unique comprise entre deux aiguillages ;</li>
 * <li>chaque aiguillage forme à lui seul un canton, pour que deux trains ne s'y croisent jamais.</li>
 * </ul>
 * L'occupant n'est modifié que par le {@link PosteDeCirculation}, sous son verrou.
 */
public class Canton {

    private final String id;
    private final List<Troncon> troncons;
    private volatile Train occupant;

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

    public boolean estAiguillage() {
        return troncons.size() == 1 && troncons.get(0) instanceof Aiguillage;
    }

    public double getLongueur() {
        double total = 0.0;
        for (Troncon t : troncons) {
            total += t.getLongueur();
        }
        return total;
    }

    public boolean estLibre() {
        return occupant == null;
    }

    public Train getOccupant() {
        return occupant;
    }

    /** Réservé au {@link PosteDeCirculation}, qui l'appelle sous son verrou. */
    void setOccupant(Train train) {
        this.occupant = train;
    }

    @Override
    public String toString() {
        return id;
    }
}
