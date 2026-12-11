package train.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Chemin qu'un train veut emprunter à la sortie de son canton : les aiguillages
 * à franchir (avec la position à leur donner) et le canton de voie qui les suit.
 * <p>
 * Le train réserve l'itinéraire en entier et d'un seul coup : il n'attend donc jamais
 * arrêté sur un aiguillage, et deux trains face à face ne peuvent pas se bloquer
 * mutuellement de part et d'autre d'un aiguillage.
 */
public class Itineraire {

    private final List<Troncon> troncons;
    private final List<Canton> cantons;
    private final List<Aiguillage> aiguillages;
    private final List<Integer> positions;

    public Itineraire() {
        this.troncons = new ArrayList<>();
        this.cantons = new ArrayList<>();
        this.aiguillages = new ArrayList<>();
        this.positions = new ArrayList<>();
    }

    private Itineraire(Itineraire autre) {
        this.troncons = new ArrayList<>(autre.troncons);
        this.cantons = new ArrayList<>(autre.cantons);
        this.aiguillages = new ArrayList<>(autre.aiguillages);
        this.positions = new ArrayList<>(autre.positions);
    }

    /** Copie de cet itinéraire prolongée par un tronçon (et son canton). */
    Itineraire avec(Troncon troncon) {
        Itineraire copie = new Itineraire(this);
        copie.troncons.add(troncon);
        Canton canton = troncon.getCanton();
        if (canton != null && !copie.cantons.contains(canton)) {
            copie.cantons.add(canton);
        }
        return copie;
    }

    /** Copie de cet itinéraire qui impose une position à un aiguillage. */
    Itineraire avecPosition(Aiguillage aiguillage, int position) {
        Itineraire copie = new Itineraire(this);
        copie.aiguillages.add(aiguillage);
        copie.positions.add(position);
        return copie;
    }

    public List<Troncon> getTroncons() {
        return Collections.unmodifiableList(troncons);
    }

    public List<Canton> getCantons() {
        return Collections.unmodifiableList(cantons);
    }

    List<Aiguillage> getAiguillages() {
        return aiguillages;
    }

    List<Integer> getPositions() {
        return positions;
    }

    /** Première gare traversée par l'itinéraire, ou null. */
    public Gare getGare() {
        for (Troncon t : cantonsDeVoie()) {
            if (t instanceof Gare) {
                return (Gare) t;
            }
        }
        return null;
    }

    public boolean contientGarage() {
        for (Troncon t : cantonsDeVoie()) {
            if (t instanceof Garage) {
                return true;
            }
        }
        return false;
    }

    /** Tous les tronçons des cantons de voie réservés (pas seulement le premier tronçon). */
    private List<Troncon> cantonsDeVoie() {
        List<Troncon> resultat = new ArrayList<>();
        for (Canton c : cantons) {
            if (!c.estAiguillage()) {
                resultat.addAll(c.getTroncons());
            }
        }
        return resultat;
    }

    @Override
    public String toString() {
        return cantons.toString();
    }
}
