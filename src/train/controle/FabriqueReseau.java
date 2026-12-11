package train.controle;

import java.util.List;
import train.modele.Aiguillage;
import train.modele.Garage;
import train.modele.Gare;
import train.modele.PlanHoraire;
import train.modele.PointConnexion;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;
import train.modele.TronconCourbe;
import train.modele.TronconDroit;

/**
 * Pose des tronçons bout à bout, comme un « crayon » qui avance sur le plan.
 * Sert au réseau de démonstration et aux tests de validation.
 */
public class FabriqueReseau {

    /** Pose une voie d'une longueur donnée à la position courante de la fabrique. */
    public interface Voie {
        void poser(FabriqueReseau fabrique, double longueur);
    }

    public static final Voie DROITE = FabriqueReseau::droit;

    private static final double HUITIEME = Math.PI / 4.0;
    private static final double LONGUEUR_AIGUILLAGE = 80.0;
    private static final double RAYON_EVITEMENT = 60.0;

    private final Reseau reseau;
    private double x;
    private double y;
    private double angle;
    private int compteurTroncons = 1;
    private int compteurAiguillages = 1;
    private Troncon dernier;
    private Troncon derniereVoiePrincipale;

    public FabriqueReseau(Reseau reseau, double x, double y, double angle) {
        this.reseau = reseau;
        this.x = x;
        this.y = y;
        this.angle = angle;
    }

    private void ajouter(Troncon t) {
        reseau.ajouterTroncon(t);
        reseau.connecterTroncon(t, 3.0);
        dernier = t;
    }

    private void avancerVers(PointConnexion p) {
        x = p.getX();
        y = p.getY();
        angle = p.getAngle();
    }

    public TronconDroit droit(double longueur) {
        TronconDroit t = new TronconDroit("T" + compteurTroncons++, x, y, angle, longueur);
        ajouter(t);
        avancerVers(t.getPointsConnexion().get(1));
        return t;
    }

    /** Arc de cercle ; un angle positif tourne dans le sens des aiguilles d'une montre à l'écran. */
    public TronconCourbe courbe(double rayon, double angleArc) {
        TronconCourbe t = new TronconCourbe("T" + compteurTroncons++, x, y, angle, rayon, angleArc);
        ajouter(t);
        avancerVers(t.getPointsConnexion().get(1));
        return t;
    }

    public Gare gare(String nom, double longueur, int dureeArretMs) {
        Gare g = new Gare("T" + compteurTroncons++, nom, x, y, angle, longueur, dureeArretMs);
        ajouter(g);
        avancerVers(g.getPointsConnexion().get(1));
        return g;
    }

    public Garage garage(double longueur, int dureeReparationMs) {
        Garage g = new Garage("T" + compteurTroncons++, x, y, angle, longueur, 1, dureeReparationMs);
        ajouter(g);
        avancerVers(g.getPointsConnexion().get(1));
        return g;
    }

    /** Aiguillage 2x1 dont seule la voie directe est reliée : il sert de limite de canton. */
    public Aiguillage aiguillageSimple() {
        Aiguillage a = new Aiguillage("A" + compteurAiguillages++, 2, x, y, angle, LONGUEUR_AIGUILLAGE, HUITIEME);
        ajouter(a);
        avancerVers(a.getPointsConnexion().get(1));
        return a;
    }

    /**
     * Évitement : la voie se dédouble puis se rejoint.
     *
     * @param longueur  longueur de la partie parallèle des voies déviées
     * @param principale voie directe (au centre)
     * @param cotePlus  voie déviée du côté +45° (à droite dans le sens de marche), ou null
     * @param coteMoins voie déviée du côté -45° (à gauche dans le sens de marche), ou null
     * @return les deux aiguillages {entrée, sortie}
     */
    public Aiguillage[] evitement(double longueur, Voie principale, Voie cotePlus, Voie coteMoins) {
        boolean triple = cotePlus != null && coteMoins != null;
        int coteUnique = (cotePlus != null) ? 1 : -1;
        double a = angle;

        Aiguillage entree = triple
                ? new Aiguillage("A" + compteurAiguillages++, 3, x, y, a, LONGUEUR_AIGUILLAGE, HUITIEME)
                : new Aiguillage("A" + compteurAiguillages++, 2, x, y, a, LONGUEUR_AIGUILLAGE, coteUnique * HUITIEME);
        ajouter(entree);
        List<PointConnexion> pts = entree.getPointsConnexion();
        // 2x1 : p1 = voie directe, p2 = déviée. 3x1 : p1 = côté -, p2 = directe, p3 = côté +.
        PointConnexion pointDirect = triple ? pts.get(2) : pts.get(1);

        double[] fin = null;
        int coteFin = 0;
        if (cotePlus != null) {
            fin = poserDeviee(triple ? pts.get(3) : pts.get(2), 1, longueur, cotePlus);
            coteFin = 1;
        }
        if (coteMoins != null) {
            fin = poserDeviee(triple ? pts.get(1) : pts.get(2), -1, longueur, coteMoins);
            coteFin = -1;
        }

        // Position de l'aiguillage de sortie, à l'endroit où la voie déviée revient vers l'axe.
        double angleRetour = a - coteFin * HUITIEME;
        double x2 = fin[0] + Math.cos(angleRetour) * LONGUEUR_AIGUILLAGE;
        double y2 = fin[1] + Math.sin(angleRetour) * LONGUEUR_AIGUILLAGE;

        // Voie directe entre les deux aiguillages.
        double xDirectSortie = x2 - Math.cos(a) * LONGUEUR_AIGUILLAGE;
        double yDirectSortie = y2 - Math.sin(a) * LONGUEUR_AIGUILLAGE;
        avancerVers(pointDirect);
        principale.poser(this, Math.hypot(xDirectSortie - pointDirect.getX(), yDirectSortie - pointDirect.getY()));
        derniereVoiePrincipale = dernier;

        Aiguillage sortie = triple
                ? new Aiguillage("A" + compteurAiguillages++, 3, x2, y2, a + Math.PI, LONGUEUR_AIGUILLAGE, HUITIEME)
                : new Aiguillage("A" + compteurAiguillages++, 2, x2, y2, a + Math.PI, LONGUEUR_AIGUILLAGE, -coteFin * HUITIEME);
        ajouter(sortie);
        if (triple) {
            entree.setPositionActive(1);
            sortie.setPositionActive(1);
        }
        x = x2;
        y = y2;
        angle = a;
        return new Aiguillage[] { entree, sortie };
    }

    private double[] poserDeviee(PointConnexion branche, int cote, double longueur, Voie voie) {
        avancerVers(branche);
        courbe(RAYON_EVITEMENT, -cote * HUITIEME);
        voie.poser(this, longueur);
        courbe(RAYON_EVITEMENT, -cote * HUITIEME);
        return new double[] { x, y };
    }

    public Troncon getDernier() {
        return dernier;
    }

    /** Voie directe du dernier évitement posé. */
    public Troncon getDerniereVoiePrincipale() {
        return derniereVoiePrincipale;
    }

    public int getProchainNumeroTroncon() {
        return compteurTroncons;
    }

    public int getProchainNumeroAiguillage() {
        return compteurAiguillages;
    }

    // ------------------------------------------------------------------
    // Réseau de démonstration
    // ------------------------------------------------------------------

    /**
     * Ovale à double voie partielle : un évitement au nord avec la Gare Nord,
     * un évitement triple au sud avec la Gare Sud et le garage de réparation.
     * Trois trains de plans différents y circulent : un direct rapide, un omnibus cadencé
     * et un fret lent qui passe régulièrement au garage.
     */
    public static FabriqueReseau construireDemo(Reseau reseau) {
        double rayon = 150.0;
        double longueurQuai = 200.0;
        FabriqueReseau f = new FabriqueReseau(reseau, 200, 130, 0.0);

        Troncon voieOuest = f.droit(40);
        f.evitement(longueurQuai, DROITE, null, (fab, l) -> fab.gare("Gare Nord", l, 1500));
        Troncon voieNord = f.getDerniereVoiePrincipale();
        f.droit(60);
        Troncon courbeEst = null;
        for (int i = 0; i < 4; i++) {
            Troncon c = f.courbe(rayon, HUITIEME);
            if (i == 1) {
                courbeEst = c;
            }
        }
        f.droit(40);
        f.evitement(longueurQuai, DROITE,
                (fab, l) -> fab.garage(l, 3000),
                (fab, l) -> fab.gare("Gare Sud", l, 1500));
        f.droit(60);
        for (int i = 0; i < 4; i++) {
            f.courbe(rayon, HUITIEME);
        }

        Train express = new Train("TGV", PlanHoraire.direct(165), voieOuest, true, reseau);
        express.setSeuilUsure(9000);
        Train omnibus = new Train("TER", PlanHoraire.cadence(85, 34,
                new PlanHoraire.Arret("Gare Sud", 3, 12),
                new PlanHoraire.Arret("Gare Nord", 3, 29)), courbeEst, true, reseau);
        omnibus.setSeuilUsure(12000);
        Train fret = new Train("FRET", PlanHoraire.direct(60), voieNord, true, reseau);
        fret.setSeuilUsure(1800);

        reseau.ajouterTrain(express);
        reseau.ajouterTrain(omnibus);
        reseau.ajouterTrain(fret);
        return f;
    }
}
