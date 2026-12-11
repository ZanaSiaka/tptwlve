package train.modele;

/**
 * Tronçon rectiligne reliant deux points de connexion.
 */
public class TronconDroit extends Troncon {

    private final double x1;
    private final double y1;
    private final double angle;
    private final double longueur;

    public TronconDroit(String id, double x1, double y1, double angle, double longueur) {
        super(id);
        this.x1 = x1;
        this.y1 = y1;
        this.angle = angle;
        this.longueur = longueur;
        double x2 = x1 + Math.cos(angle) * longueur;
        double y2 = y1 + Math.sin(angle) * longueur;
        pointsConnexion.add(new PointConnexion(x1, y1, angle + Math.PI));
        pointsConnexion.add(new PointConnexion(x2, y2, angle));
    }

    public double getX1() {
        return x1;
    }

    public double getY1() {
        return y1;
    }

    public double getAngle() {
        return angle;
    }

    @Override
    public double getLongueur() {
        return longueur;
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
}
