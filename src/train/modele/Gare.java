package train.modele;

/**
 * Gare permettant l'arrêt temporaire des trains (étape 6).
 */
public class Gare extends TronconDroit {

    private final String nom;
    private final int dureeArretMs;

    public Gare(String id, String nom, double x1, double y1, double angle, double longueur, int dureeArretMs) {
        super(id, x1, y1, angle, longueur);
        this.nom = nom;
        this.dureeArretMs = dureeArretMs;
    }

    public String getNom() {
        return nom;
    }

    public int getDureeArretMs() {
        return dureeArretMs;
    }
}
