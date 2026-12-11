package train.modele;

/**
 * Tronçon courbe (par exemple 1/8 de cercle, soit +/- PI/4 radians).
 */
public class TronconCourbe extends Troncon {

    private final double x1;
    private final double y1;
    private final double angleDepart;
    private final double rayon;
    private final double angleArc;
    private final double centreX;
    private final double centreY;

    public TronconCourbe(String id, double x1, double y1, double angleDepart, double rayon, double angleArc) {
        super(id);
        this.x1 = x1;
        this.y1 = y1;
        this.angleDepart = angleDepart;
        this.rayon = rayon;
        this.angleArc = angleArc;

        double signe = (angleArc >= 0) ? 1.0 : -1.0;
        // Centre perpendiculaire à la tangente de départ
        this.centreX = x1 - signe * rayon * Math.sin(angleDepart);
        this.centreY = y1 + signe * rayon * Math.cos(angleDepart);

        double angleFin = angleDepart + angleArc;
        double x2 = centreX + signe * rayon * Math.sin(angleFin);
        double y2 = centreY - signe * rayon * Math.cos(angleFin);

        pointsConnexion.add(new PointConnexion(x1, y1, angleDepart + Math.PI));
        pointsConnexion.add(new PointConnexion(x2, y2, angleFin));
    }

    public double getX1() {
        return x1;
    }

    public double getY1() {
        return y1;
    }

    public double getAngleDepart() {
        return angleDepart;
    }

    public double getRayon() {
        return rayon;
    }

    public double getAngleArc() {
        return angleArc;
    }

    public double getCentreX() {
        return centreX;
    }

    public double getCentreY() {
        return centreY;
    }

    @Override
    public double getLongueur() {
        return Math.abs(rayon * angleArc);
    }

    @Override
    public Troncon getTronconSuivant(Troncon provenance) {
        if (pointsConnexion.size() < 2) {
            return null;
        }
        Troncon t0 = pointsConnexion.get(0).getTronconConnecte();
        Troncon t1 = pointsConnexion.get(1).getTronconConnecte();
        return (provenance == t0) ? t1 : t0;
    }

    @Override
    public double[] getCoordonnees(double avancement, PointConnexion entree, PointConnexion sortie) {
        double longueur = Math.max(1.0, getLongueur());
        double t = Math.max(0.0, Math.min(1.0, avancement / longueur));
        boolean sensDirect = (pointsConnexion.size() >= 2 && entree == pointsConnexion.get(0));
        double theta = sensDirect
                ? angleDepart + t * angleArc
                : angleDepart + (1.0 - t) * angleArc;
        double signe = (angleArc >= 0) ? 1.0 : -1.0;
        double x = centreX + signe * rayon * Math.sin(theta);
        double y = centreY - signe * rayon * Math.cos(theta);
        double angle = sensDirect ? theta : theta + Math.PI;
        return new double[] { x, y, angle };
    }
}
