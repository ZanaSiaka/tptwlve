package train.modele;

/**
 * Plan horaire d'un train définissant sa vitesse nominale, sa vitesse minimale
 * et le calcul de la vitesse anticipée pour éviter un arrêt complet.
 */
public class PlanHoraire {

    private volatile double vitesseNominale;
    private volatile double vitesseMinimale;

    public PlanHoraire(double vitesseNominale) {
        this(vitesseNominale, Math.max(15.0, vitesseNominale * 0.25));
    }

    public PlanHoraire(double vitesseNominale, double vitesseMinimale) {
        this.vitesseNominale = vitesseNominale;
        this.vitesseMinimale = Math.min(vitesseNominale, Math.max(5.0, vitesseMinimale));
    }

    public double getVitesseNominale() {
        return vitesseNominale;
    }

    public void setVitesseNominale(double vitesseNominale) {
        this.vitesseNominale = Math.max(10.0, vitesseNominale);
        this.vitesseMinimale = Math.min(this.vitesseNominale, Math.max(5.0, this.vitesseNominale * 0.25));
    }

    public double getVitesseMinimale() {
        return vitesseMinimale;
    }

    /**
     * Calcule une vitesse réduite (> 0) pour parcourir la distance restante
     * pendant le temps estimé de libération du conflit.
     */
    public double calculerVitesseAnticipee(double distanceAvantConflit, double tempsLiberationEstime) {
        if (tempsLiberationEstime <= 0.0) {
            return vitesseNominale;
        }
        double cible = distanceAvantConflit / tempsLiberationEstime;
        return Math.max(vitesseMinimale, Math.min(vitesseNominale, cible));
    }
}
