package train.modele;

/**
 * Aiguillage reliant N entrées (2x1 à l'étape 3, puis 3x1 et 4x1 à l'étape 6) à une sortie commune.
 * Le point d'index 0 représente la sortie commune ; les points 1..nbEntrees représentent les branches.
 */
public class Aiguillage extends Troncon {

    private final int nbEntrees;
    private final double x;
    private final double y;
    private final double angle;
    private final double longueur;
    private final double angleDeviation;
    private int positionActive;
    private volatile boolean modeAutomatique;

    public Aiguillage(String id, int nbEntrees, double x, double y, double angle, double longueur, double angleDeviation) {
        super(id);
        this.nbEntrees = nbEntrees;
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.longueur = longueur;
        this.angleDeviation = angleDeviation;
        this.positionActive = 0;
        this.modeAutomatique = false;

        // Point 0 : sortie commune
        pointsConnexion.add(new PointConnexion(x, y, angle + Math.PI));

        if (nbEntrees == 2) {
            // 2x1 : branche droite + branche déviée
            double xDroite = x + Math.cos(angle) * longueur;
            double yDroite = y + Math.sin(angle) * longueur;
            pointsConnexion.add(new PointConnexion(xDroite, yDroite, angle));

            double angleBranche = angle + angleDeviation;
            double xBranche = x + Math.cos(angleBranche) * longueur;
            double yBranche = y + Math.sin(angleBranche) * longueur;
            pointsConnexion.add(new PointConnexion(xBranche, yBranche, angleBranche));
        } else {
            // 3x1, 4x1, ... : répartition symétrique autour de l'axe principal
            double pas = Math.abs(angleDeviation);
            double debut = -((nbEntrees - 1) / 2.0) * pas;
            for (int i = 0; i < nbEntrees; i++) {
                double angleBranche = angle + debut + i * pas;
                double xBranche = x + Math.cos(angleBranche) * longueur;
                double yBranche = y + Math.sin(angleBranche) * longueur;
                pointsConnexion.add(new PointConnexion(xBranche, yBranche, angleBranche));
            }
        }
    }

    public int getNbEntrees() {
        return nbEntrees;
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

    public double getAngleDeviation() {
        return angleDeviation;
    }

    public synchronized int getPositionActive() {
        return positionActive;
    }

    public synchronized void setPositionActive(int index) {
        if (index >= 0 && index < nbEntrees) {
            this.positionActive = index;
        }
    }

    public synchronized void basculer() {
        positionActive = (positionActive + 1) % nbEntrees;
    }

    public boolean estModeAutomatique() {
        return modeAutomatique;
    }

    public void setModeAutomatique(boolean modeAutomatique) {
        this.modeAutomatique = modeAutomatique;
    }

    /**
     * En mode automatique, aligne l'aiguillage sur la branche d'arrivée
     * ou alterne vers une branche libre lorsque le train arrive par la sortie commune.
     */
    public synchronized void basculerSiAutomatique(PointConnexion entree) {
        if (!modeAutomatique || entree == null || pointsConnexion.isEmpty()) {
            return;
        }
        int idx = pointsConnexion.indexOf(entree);
        if (idx >= 1) {
            positionActive = idx - 1;
        } else if (idx == 0) {
            // Alterne la voie, en privilégiant une branche dont le canton suivant est libre
            for (int offset = 1; offset <= nbEntrees; offset++) {
                int candidat = (positionActive + offset) % nbEntrees;
                Troncon voisin = pointsConnexion.get(candidat + 1).getTronconConnecte();
                if (voisin != null && (voisin.getCanton() == null || voisin.getCanton().estLibre())) {
                    positionActive = candidat;
                    return;
                }
            }
            basculer();
        }
    }

    @Override
    public double getLongueur() {
        return longueur;
    }

    @Override
    public Troncon getTronconSuivant(Troncon provenance) {
        if (pointsConnexion.isEmpty()) {
            return null;
        }
        Troncon sortie = pointsConnexion.get(0).getTronconConnecte();
        if (provenance == sortie) {
            int indexBranche = positionActive + 1;
            if (indexBranche < pointsConnexion.size()) {
                return pointsConnexion.get(indexBranche).getTronconConnecte();
            }
            return null;
        }
        return sortie;
    }

    @Override
    public synchronized PointConnexion getPointSortie(PointConnexion entree) {
        if (pointsConnexion.isEmpty()) {
            return null;
        }
        int indexBrancheActive = positionActive + 1;
        if (indexBrancheActive >= pointsConnexion.size()) {
            return null;
        }
        if (entree == pointsConnexion.get(0)) {
            return pointsConnexion.get(indexBrancheActive);
        }
        if (entree == pointsConnexion.get(indexBrancheActive)) {
            return pointsConnexion.get(0);
        }
        return null;
    }
}
