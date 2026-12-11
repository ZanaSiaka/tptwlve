package train.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Élément de voie ferrée abstrait possédant des points de connexion.
 */
public abstract class Troncon {

    protected final String id;
    protected final List<PointConnexion> pointsConnexion;
    protected Canton canton;

    protected Troncon(String id) {
        this.id = id;
        this.pointsConnexion = new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public List<PointConnexion> getPointsConnexion() {
        return Collections.unmodifiableList(pointsConnexion);
    }

    public Canton getCanton() {
        return canton;
    }

    public void setCanton(Canton canton) {
        this.canton = canton;
    }

    public abstract double getLongueur();

    public abstract Troncon getTronconSuivant(Troncon provenance);

    /**
     * Retourne le point de sortie correspondant à un point d'entrée donné,
     * ou null si le passage est impossible (ex. aiguillage non aligné).
     */
    public PointConnexion getPointSortie(PointConnexion entree) {
        if (pointsConnexion.size() < 2) {
            return null;
        }
        return (entree == pointsConnexion.get(0)) ? pointsConnexion.get(1) : pointsConnexion.get(0);
    }

    /**
     * Retourne le point de connexion de ce tronçon relié au tronçon voisin donné.
     */
    public PointConnexion trouverPointConnexionPour(Troncon voisin, PointConnexion reference) {
        PointConnexion meilleur = null;
        double meilleureDist = Double.MAX_VALUE;
        for (PointConnexion p : pointsConnexion) {
            if (p.getTronconConnecte() == voisin) {
                if (reference == null) {
                    return p;
                }
                double d = Math.hypot(p.getX() - reference.getX(), p.getY() - reference.getY());
                if (d < meilleureDist) {
                    meilleureDist = d;
                    meilleur = p;
                }
            }
        }
        return meilleur;
    }

    /**
     * Calcule {x, y, angle} pour un avancement donné entre entree et sortie.
     */
    public double[] getCoordonnees(double avancement, PointConnexion entree, PointConnexion sortie) {
        if (entree == null || sortie == null) {
            return new double[] { 0, 0, 0 };
        }
        double longueur = Math.max(1.0, getLongueur());
        double t = Math.max(0.0, Math.min(1.0, avancement / longueur));
        double x = entree.getX() + t * (sortie.getX() - entree.getX());
        double y = entree.getY() + t * (sortie.getY() - entree.getY());
        double angle = Math.atan2(sortie.getY() - entree.getY(), sortie.getX() - entree.getX());
        return new double[] { x, y, angle };
    }
}
