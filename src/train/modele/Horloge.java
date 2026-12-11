package train.modele;

/**
 * Horloge de simulation partagée par tous les trains.
 * Elle peut être mise en pause et accélérée (facteur de temps), ce qui sert aussi aux tests.
 */
public class Horloge {

    private long dernierInstantReel;
    private double temps;
    private double facteur;
    private boolean enPause;

    public Horloge() {
        this.dernierInstantReel = System.nanoTime();
        this.temps = 0.0;
        this.facteur = 1.0;
        this.enPause = true;
    }

    private void avancer() {
        long maintenant = System.nanoTime();
        if (!enPause) {
            temps += (maintenant - dernierInstantReel) / 1e9 * facteur;
        }
        dernierInstantReel = maintenant;
    }

    /** Temps de simulation écoulé, en secondes. */
    public synchronized double maintenant() {
        avancer();
        return temps;
    }

    public synchronized void demarrer() {
        avancer();
        enPause = false;
    }

    public synchronized void pause() {
        avancer();
        enPause = true;
    }

    public synchronized void reinitialiser() {
        avancer();
        temps = 0.0;
    }

    public synchronized double getFacteur() {
        return facteur;
    }

    public synchronized void setFacteur(double facteur) {
        avancer();
        this.facteur = Math.max(0.1, facteur);
    }

    public synchronized boolean estEnPause() {
        return enPause;
    }
}
