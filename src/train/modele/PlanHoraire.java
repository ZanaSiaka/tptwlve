package train.modele;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Plan horaire d'un train : sa vitesse de marche et la liste de ses arrêts.
 * <p>
 * Trois sortes de plans :
 * <ul>
 * <li><b>omnibus</b> : le train s'arrête à toutes les gares, pendant la durée propre à chaque gare ;</li>
 * <li><b>direct</b> : le train ne s'arrête dans aucune gare ;</li>
 * <li><b>cadencé</b> : le train dessert des gares précises avec une heure de départ prévue,
 * le tout se répétant à chaque période. Arrivé en avance, il attend l'heure ;
 * arrivé en retard, il repart après l'arrêt minimal et le retard est mesuré.</li>
 * </ul>
 */
public class PlanHoraire {

    /** Arrêt prévu dans une gare, avec l'heure de départ prévue (en secondes depuis le début du cycle). */
    public static class Arret {
        private final String gare;
        private final double dureeMinimale;
        private final double departPrevu;

        public Arret(String gare, double dureeMinimale, double departPrevu) {
            this.gare = gare;
            this.dureeMinimale = dureeMinimale;
            this.departPrevu = departPrevu;
        }

        public String getGare() {
            return gare;
        }

        public double getDureeMinimale() {
            return dureeMinimale;
        }

        public double getDepartPrevu() {
            return departPrevu;
        }
    }

    private enum Type { OMNIBUS, DIRECT, CADENCE }

    private final Type type;
    private final List<Arret> arrets;
    private final double periode;
    private volatile double vitesseNominale;
    private volatile double vitesseMinimale;
    private int indexProchainArret;
    private int cycle;
    private double dernierEcart;
    private boolean ecartConnu;

    private PlanHoraire(Type type, double vitesseNominale, double periode, List<Arret> arrets) {
        this.type = type;
        this.periode = periode;
        this.arrets = new ArrayList<>(arrets);
        setVitesseNominale(vitesseNominale);
    }

    /** Plan omnibus par défaut (arrêt dans chaque gare). */
    public PlanHoraire(double vitesseNominale) {
        this(Type.OMNIBUS, vitesseNominale, 0.0, Collections.emptyList());
    }

    public static PlanHoraire omnibus(double vitesseNominale) {
        return new PlanHoraire(vitesseNominale);
    }

    public static PlanHoraire direct(double vitesseNominale) {
        return new PlanHoraire(Type.DIRECT, vitesseNominale, 0.0, Collections.emptyList());
    }

    public static PlanHoraire cadence(double vitesseNominale, double periode, Arret... arrets) {
        return new PlanHoraire(Type.CADENCE, vitesseNominale, periode, Arrays.asList(arrets));
    }

    // ------------------------------------------------------------------
    // Vitesses
    // ------------------------------------------------------------------

    public double getVitesseNominale() {
        return vitesseNominale;
    }

    public void setVitesseNominale(double vitesseNominale) {
        this.vitesseNominale = Math.max(10.0, vitesseNominale);
        this.vitesseMinimale = Math.min(this.vitesseNominale, Math.max(12.0, this.vitesseNominale * 0.25));
    }

    public double getVitesseMinimale() {
        return vitesseMinimale;
    }

    /**
     * Vitesse réduite pour parcourir {@code distanceAvantConflit} en {@code tempsLiberationEstime} :
     * le train arrive au moment où la voie se libère, sans s'arrêter.
     * Elle reste comprise entre la vitesse minimale et la vitesse nominale.
     */
    public double calculerVitesseAnticipee(double distanceAvantConflit, double tempsLiberationEstime) {
        if (tempsLiberationEstime <= 0.0) {
            return vitesseNominale;
        }
        double cible = distanceAvantConflit / tempsLiberationEstime;
        return Math.max(vitesseMinimale, Math.min(vitesseNominale, cible));
    }

    // ------------------------------------------------------------------
    // Arrêts
    // ------------------------------------------------------------------

    public boolean estDirect() {
        return type == Type.DIRECT;
    }

    public boolean estCadence() {
        return type == Type.CADENCE;
    }

    public List<Arret> getArrets() {
        return Collections.unmodifiableList(arrets);
    }

    /** Prochain arrêt d'un plan cadencé (null pour un plan omnibus ou direct). */
    public synchronized Arret getProchainArret() {
        if (type != Type.CADENCE || arrets.isEmpty()) {
            return null;
        }
        return arrets.get(indexProchainArret);
    }

    /** Heure de départ prévue du prochain arrêt, en temps de simulation. */
    public synchronized double getDepartPrevuProchainArret() {
        Arret a = getProchainArret();
        return (a == null) ? 0.0 : a.getDepartPrevu() + cycle * periode;
    }

    public synchronized boolean doitSArreter(Gare gare) {
        switch (type) {
            case OMNIBUS:
                return true;
            case DIRECT:
                return false;
            default:
                Arret a = getProchainArret();
                return a != null && a.getGare().equals(gare.getNom());
        }
    }

    /** Heure de départ de la gare pour un train arrivé à l'instant {@code arrivee}. */
    public synchronized double calculerDepart(Gare gare, double arrivee) {
        if (type != Type.CADENCE) {
            return arrivee + gare.getDureeArretMs() / 1000.0;
        }
        Arret a = getProchainArret();
        double prevu = a.getDepartPrevu() + cycle * periode;
        return Math.max(arrivee + a.getDureeMinimale(), prevu);
    }

    /** Enregistre le départ effectif : calcule l'écart à l'horaire et passe à l'arrêt suivant. */
    public synchronized void validerDepart(double departEffectif) {
        if (type != Type.CADENCE || arrets.isEmpty()) {
            return;
        }
        dernierEcart = departEffectif - getDepartPrevuProchainArret();
        ecartConnu = true;
        indexProchainArret++;
        if (indexProchainArret >= arrets.size()) {
            indexProchainArret = 0;
            cycle++;
        }
    }

    /** Retard (positif) ou avance mesuré au dernier départ ; NaN si inconnu. */
    public synchronized double getDernierEcart() {
        return ecartConnu ? dernierEcart : Double.NaN;
    }

    public synchronized void reinitialiser() {
        indexProchainArret = 0;
        cycle = 0;
        ecartConnu = false;
    }

    public String getDescription() {
        switch (type) {
            case OMNIBUS:
                return "Omnibus";
            case DIRECT:
                return "Direct";
            default:
                return String.format("Cadencé %.0f s", periode);
        }
    }
}
