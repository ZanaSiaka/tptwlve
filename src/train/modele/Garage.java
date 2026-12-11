package train.modele;

/**
 * Garage de réparation pour les trains (étape 6).
 */
public class Garage extends TronconDroit {

    private final int capacite;
    private final int dureeReparationMs;

    public Garage(String id, double x1, double y1, double angle, double longueur, int capacite) {
        this(id, x1, y1, angle, longueur, capacite, 1200);
    }

    public Garage(String id, double x1, double y1, double angle, double longueur, int capacite, int dureeReparationMs) {
        super(id, x1, y1, angle, longueur);
        this.capacite = capacite;
        this.dureeReparationMs = dureeReparationMs;
    }

    public int getCapacite() {
        return capacite;
    }

    public int getDureeReparationMs() {
        return dureeReparationMs;
    }
}
