package train.modele;

/**
 * Représente une extrémité d'un tronçon permettant de le relier à un autre tronçon.
 */
public class PointConnexion {

    private double x;
    private double y;
    private double angle;
    private Troncon tronconConnecte;

    public PointConnexion(double x, double y, double angle) {
        this.x = x;
        this.y = y;
        this.angle = angle;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getAngle() {
        return angle;
    }

    public boolean estProcheDe(double px, double py, double rayon) {
        double dx = this.x - px;
        double dy = this.y - py;
        return Math.hypot(dx, dy) <= rayon;
    }

    public Troncon getTronconConnecte() {
        return tronconConnecte;
    }

    public void setTronconConnecte(Troncon troncon) {
        this.tronconConnecte = troncon;
    }
}
