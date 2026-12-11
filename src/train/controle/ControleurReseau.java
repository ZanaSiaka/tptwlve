package train.controle;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import train.modele.Aiguillage;
import train.modele.Garage;
import train.modele.Gare;
import train.modele.PointConnexion;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;
import train.modele.TronconCourbe;
import train.modele.TronconDroit;

/**
 * Contrôleur chargé de l'édition du réseau (pose de tronçons, aiguillages, trains, sauvegarde).
 */
public class ControleurReseau {

    public static final double RAYON_AIMANT = 24.0;
    public static final double LONGUEUR_DEFAUT = 80.0;
    public static final double RAYON_COURBE_DEFAUT = 100.0;
    public static final double HUITIEME_CERCLE = Math.PI / 4.0;

    private final Reseau reseau;
    private ModeOutil outilActif;
    private double angleCourant;
    private int sensCourbe;
    private int compteurId;
    private int compteurTrain;

    public ControleurReseau(Reseau reseau) {
        this.reseau = reseau;
        this.outilActif = ModeOutil.SELECTION;
        this.angleCourant = 0.0;
        this.sensCourbe = 1;
        this.compteurId = 1;
        this.compteurTrain = 1;
    }

    public Reseau getReseau() {
        return reseau;
    }

    public ModeOutil getOutilActif() {
        return outilActif;
    }

    public void setOutilActif(ModeOutil outil) {
        this.outilActif = outil;
    }

    public double getAngleCourant() {
        return angleCourant;
    }

    public int getSensCourbe() {
        return sensCourbe;
    }

    /**
     * Pivote l'angle de pose par pas de 45 degrés (1/8 de cercle).
     */
    public void pivoter(int pas) {
        angleCourant += pas * HUITIEME_CERCLE;
    }

    /**
     * Inverse le sens de courbure ou de déviation d'aiguillage (+45° / -45°).
     */
    public void inverserSensCourbe() {
        sensCourbe = -sensCourbe;
    }

    /**
     * Construit un aperçu du tronçon qui serait posé à (x, y) sans l'ajouter au réseau.
     */
    public Troncon calculerApercu(double x, double y) {
        if (!estOutilPoseTroncon()) {
            return null;
        }
        return construireTroncon("apercu", x, y);
    }

    /**
     * Construit un aperçu du tronçon étiré par glisser-déposer entre (x1, y1) et (x2, y2).
     */
    public Troncon calculerApercuGlisse(double x1, double y1, double x2, double y2) {
        if (!estOutilPoseTroncon()) {
            return null;
        }
        return construireTronconGlisse("apercu", x1, y1, x2, y2);
    }

    /**
     * Pose un tronçon dont la longueur (et éventuellement l'angle) est définie par glisser-déposer.
     */
    public void poserTronconGlisse(double x1, double y1, double x2, double y2) {
        if (!estOutilPoseTroncon()) {
            return;
        }
        Troncon nouveau = construireTronconGlisse("T" + (compteurId++), x1, y1, x2, y2);
        if (nouveau != null) {
            reseau.ajouterTroncon(nouveau);
            reseau.connecterTroncon(nouveau, RAYON_AIMANT);
        }
    }

    public boolean estOutilPoseTroncon() {
        return outilActif == ModeOutil.TRONCON_DROIT
                || outilActif == ModeOutil.TRONCON_COURBE
                || outilActif == ModeOutil.AIGUILLAGE_2X1
                || outilActif == ModeOutil.AIGUILLAGE_3X1
                || outilActif == ModeOutil.AIGUILLAGE_4X1
                || outilActif == ModeOutil.GARE
                || outilActif == ModeOutil.GARAGE;
    }

    public void gererClic(double x, double y) {
        switch (outilActif) {
            case SELECTION:
                basculerAiguillageProche(x, y);
                break;
            case SUPPRIMER:
                supprimerTronconProche(x, y);
                break;
            case TRONCON_DROIT:
            case TRONCON_COURBE:
            case AIGUILLAGE_2X1:
            case AIGUILLAGE_3X1:
            case AIGUILLAGE_4X1:
            case GARE:
            case GARAGE:
                Troncon nouveau = construireTroncon("T" + (compteurId++), x, y);
                if (nouveau != null) {
                    reseau.ajouterTroncon(nouveau);
                    reseau.connecterTroncon(nouveau, RAYON_AIMANT);
                }
                break;
            case TRAIN:
                ajouterTrainProche(x, y);
                break;
        }
    }

    private void ajouterTrainProche(double x, double y) {
        Troncon cible = trouverTronconProche(x, y, RAYON_AIMANT * 2);
        if (cible != null) {
            reseau.ajouterTrain(new Train("TR" + (compteurTrain++), 90.0, cible, reseau));
        }
    }

    private Troncon construireTroncon(String id, double x, double y) {
        double px = x;
        double py = y;
        double angle = angleCourant;

        PointConnexion pointProche = reseau.trouverPointProche(x, y, RAYON_AIMANT);
        if (pointProche != null && pointProche.getTronconConnecte() == null) {
            px = pointProche.getX();
            py = pointProche.getY();
            angle = pointProche.getAngle();
        }

        return creerSelonOutil(id, px, py, angle, LONGUEUR_DEFAUT, RAYON_COURBE_DEFAUT);
    }

    private Troncon construireTronconGlisse(String id, double x1, double y1, double x2, double y2) {
        double px = x1;
        double py = y1;
        boolean departAimante = false;
        double angle = Math.atan2(y2 - y1, x2 - x1);

        PointConnexion pointProche = reseau.trouverPointProche(x1, y1, RAYON_AIMANT);
        if (pointProche != null && pointProche.getTronconConnecte() == null) {
            px = pointProche.getX();
            py = pointProche.getY();
            angle = pointProche.getAngle();
            departAimante = true;
        }

        double finX = x2;
        double finY = y2;
        PointConnexion pointFin = reseau.trouverPointProche(x2, y2, RAYON_AIMANT);
        if (pointFin != null && pointFin != pointProche && pointFin.getTronconConnecte() == null) {
            finX = pointFin.getX();
            finY = pointFin.getY();
            if (outilActif == ModeOutil.TRONCON_DROIT
                    || outilActif == ModeOutil.GARE
                    || outilActif == ModeOutil.GARAGE
                    || !departAimante) {
                angle = Math.atan2(finY - py, finX - px);
            }
        }

        double dist = Math.hypot(finX - px, finY - py);
        double longueur = Math.max(30.0, dist);
        double rayon = Math.max(40.0, dist / (2.0 * Math.sin(Math.PI / 8.0)));
        return creerSelonOutil(id, px, py, angle, longueur, rayon);
    }

    private Troncon creerSelonOutil(String id, double px, double py, double angle,
                                    double longueur, double rayon) {
        switch (outilActif) {
            case TRONCON_DROIT:
                return new TronconDroit(id, px, py, angle, longueur);
            case TRONCON_COURBE:
                return new TronconCourbe(id, px, py, angle, rayon, sensCourbe * HUITIEME_CERCLE);
            case AIGUILLAGE_2X1:
                return new Aiguillage(id, 2, px, py, angle, longueur, sensCourbe * HUITIEME_CERCLE);
            case AIGUILLAGE_3X1:
                return new Aiguillage(id, 3, px, py, angle, longueur, HUITIEME_CERCLE);
            case AIGUILLAGE_4X1:
                return new Aiguillage(id, 4, px, py, angle, longueur, Math.PI / 6.0);
            case GARE:
                return new Gare(id, "Gare " + id, px, py, angle, longueur, 800);
            case GARAGE:
                return new Garage(id, px, py, angle, longueur, 1, 1200);
            default:
                return null;
        }
    }

    private void basculerAiguillageProche(double x, double y) {
        Troncon cible = trouverTronconProche(x, y, RAYON_AIMANT);
        if (cible instanceof Aiguillage) {
            ((Aiguillage) cible).basculer();
        }
    }

    private void supprimerTronconProche(double x, double y) {
        Troncon cible = trouverTronconProche(x, y, RAYON_AIMANT);
        if (cible != null) {
            reseau.supprimerTroncon(cible);
        }
    }

    private Troncon trouverTronconProche(double x, double y, double rayon) {
        Troncon meilleur = null;
        double meilleureDist = rayon;
        for (Troncon t : reseau.getTroncons()) {
            for (PointConnexion p : t.getPointsConnexion()) {
                double d = Math.hypot(p.getX() - x, p.getY() - y);
                if (d <= meilleureDist) {
                    meilleureDist = d;
                    meilleur = t;
                }
            }
        }
        return meilleur;
    }

    public void sauvegarder(File fichier) throws IOException {
        try (PrintWriter out = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(fichier), StandardCharsets.UTF_8))) {
            for (Troncon t : reseau.getTroncons()) {
                if (t instanceof Gare) {
                    Gare g = (Gare) t;
                    out.printf(Locale.US, "GARE;%s;%s;%.4f;%.4f;%.6f;%.4f;%d%n",
                            g.getId(), g.getNom(), g.getX1(), g.getY1(),
                            g.getAngle(), g.getLongueur(), g.getDureeArretMs());
                } else if (t instanceof Garage) {
                    Garage ga = (Garage) t;
                    out.printf(Locale.US, "GARAGE;%s;%.4f;%.4f;%.6f;%.4f;%d;%d%n",
                            ga.getId(), ga.getX1(), ga.getY1(), ga.getAngle(),
                            ga.getLongueur(), ga.getCapacite(), ga.getDureeReparationMs());
                } else if (t instanceof TronconDroit) {
                    TronconDroit d = (TronconDroit) t;
                    out.printf(Locale.US, "DROIT;%s;%.4f;%.4f;%.6f;%.4f%n",
                            d.getId(), d.getX1(), d.getY1(), d.getAngle(), d.getLongueur());
                } else if (t instanceof TronconCourbe) {
                    TronconCourbe c = (TronconCourbe) t;
                    out.printf(Locale.US, "COURBE;%s;%.4f;%.4f;%.6f;%.4f;%.6f%n",
                            c.getId(), c.getX1(), c.getY1(), c.getAngleDepart(), c.getRayon(), c.getAngleArc());
                } else if (t instanceof Aiguillage) {
                    Aiguillage a = (Aiguillage) t;
                    out.printf(Locale.US, "AIGUILLAGE;%s;%d;%.4f;%.4f;%.6f;%.4f;%.6f;%d%n",
                            a.getId(), a.getNbEntrees(), a.getX(), a.getY(),
                            a.getAngle(), a.getLongueur(), a.getAngleDeviation(), a.getPositionActive());
                }
            }
        }
    }

    public void charger(File fichier) throws IOException {
        reseau.vider();
        compteurId = 1;
        compteurTrain = 1;
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(new FileInputStream(fichier), StandardCharsets.UTF_8))) {
            String ligne;
            while ((ligne = in.readLine()) != null) {
                ligne = ligne.trim();
                if (ligne.isEmpty()) {
                    continue;
                }
                String[] parts = ligne.split(";");
                Troncon t = parserLigne(parts);
                if (t != null) {
                    reseau.ajouterTroncon(t);
                    reseau.connecterTroncon(t, 2.0);
                    compteurId++;
                }
            }
        }
    }

    public void effacerTout() {
        reseau.vider();
        compteurId = 1;
        compteurTrain = 1;
    }

    /**
     * Construit un grand réseau de démonstration multi-boucles :
     * 8 aiguillages (Auto/Manuel), 5 gares, 2 garages, 3 voies d'évitement et 6 trains.
     */
    public void chargerReseauDemo() {
        effacerTout();
        double x = 160;
        double yNord = 80;
        double rBoucle = 100.0;
        double ySud = yNord + 2 * rBoucle + 180.0; // 460.0

        // 1. Ligne Nord : A1 -> Gare Nord -> A2 -> A3 -> Gare Nord-Est -> A4
        Aiguillage a1 = new Aiguillage("A1", 2, x, yNord, 0.0, 80, HUITIEME_CERCLE);
        a1.setModeAutomatique(true);
        reseau.ajouterTroncon(a1);
        PointConnexion fin = a1.getPointsConnexion().get(1);

        Gare gareNord = new Gare("T2", "Gare Nord", fin.getX(), fin.getY(), 0.0, 120, 400);
        reseau.ajouterTroncon(gareNord);
        reseau.connecterTroncon(gareNord, 5.0);
        fin = gareNord.getPointsConnexion().get(1);

        Aiguillage a2 = new Aiguillage("A2", 2, fin.getX() + 80, yNord, Math.PI, 80, -HUITIEME_CERCLE);
        a2.setModeAutomatique(true);
        reseau.ajouterTroncon(a2);
        reseau.connecterTroncon(a2, 5.0);

        Aiguillage a3 = new Aiguillage("A3", 2, a2.getX(), yNord, 0.0, 80, HUITIEME_CERCLE);
        a3.setModeAutomatique(true);
        reseau.ajouterTroncon(a3);
        reseau.connecterTroncon(a3, 5.0);
        fin = a3.getPointsConnexion().get(1);

        Gare gareNordEst = new Gare("T5", "Gare Nord-Est", fin.getX(), fin.getY(), 0.0, 120, 400);
        reseau.ajouterTroncon(gareNordEst);
        reseau.connecterTroncon(gareNordEst, 5.0);
        fin = gareNordEst.getPointsConnexion().get(1);

        Aiguillage a4 = new Aiguillage("A4", 2, fin.getX() + 80, yNord, Math.PI, 80, -HUITIEME_CERCLE);
        a4.setModeAutomatique(true);
        reseau.ajouterTroncon(a4);
        reseau.connecterTroncon(a4, 5.0);
        fin = a4.getPointsConnexion().get(0);

        // 2. Côté Est : quart de cercle -> Gare Est -> quart de cercle
        int id = 7;
        for (int i = 0; i < 2; i++) {
            TronconCourbe c = new TronconCourbe("T" + (id++), fin.getX(), fin.getY(),
                    fin.getAngle(), rBoucle, HUITIEME_CERCLE);
            reseau.ajouterTroncon(c);
            reseau.connecterTroncon(c, 5.0);
            fin = c.getPointsConnexion().get(1);
        }

        Gare gareEst = new Gare("T" + (id++), "Gare Est", fin.getX(), fin.getY(), fin.getAngle(), 180, 400);
        reseau.ajouterTroncon(gareEst);
        reseau.connecterTroncon(gareEst, 5.0);
        fin = gareEst.getPointsConnexion().get(1);

        for (int i = 0; i < 2; i++) {
            TronconCourbe c = new TronconCourbe("T" + (id++), fin.getX(), fin.getY(),
                    fin.getAngle(), rBoucle, HUITIEME_CERCLE);
            reseau.ajouterTroncon(c);
            reseau.connecterTroncon(c, 5.0);
            fin = c.getPointsConnexion().get(1);
        }

        // 3. Ligne Sud : A5 -> Tronçon -> A6 -> A7 (Garage Sud) -> Gare Sud -> A8 (Garage Ouest)
        Aiguillage a5 = new Aiguillage("A5", 2, fin.getX(), ySud, Math.PI, 80, HUITIEME_CERCLE);
        a5.setModeAutomatique(true);
        reseau.ajouterTroncon(a5);
        reseau.connecterTroncon(a5, 5.0);
        fin = a5.getPointsConnexion().get(1);

        TronconDroit sudEst = new TronconDroit("T" + (id++), fin.getX(), fin.getY(), Math.PI, 120);
        reseau.ajouterTroncon(sudEst);
        reseau.connecterTroncon(sudEst, 5.0);
        fin = sudEst.getPointsConnexion().get(1);

        Aiguillage a6 = new Aiguillage("A6", 2, fin.getX() - 80, ySud, 0.0, 80, -HUITIEME_CERCLE);
        a6.setModeAutomatique(true);
        reseau.ajouterTroncon(a6);
        reseau.connecterTroncon(a6, 5.0);

        Aiguillage a7 = new Aiguillage("A7", 2, a6.getX(), ySud, Math.PI, 80, -HUITIEME_CERCLE);
        a7.setModeAutomatique(false); // Manuel : garage Sud
        reseau.ajouterTroncon(a7);
        reseau.connecterTroncon(a7, 5.0);

        PointConnexion pGarSud = a7.getPointsConnexion().get(2);
        Garage garageSud = new Garage("T" + (id++), pGarSud.getX(), pGarSud.getY(), pGarSud.getAngle(), 85, 1, 600);
        reseau.ajouterTroncon(garageSud);
        reseau.connecterTroncon(garageSud, 5.0);

        fin = a7.getPointsConnexion().get(1);
        Gare gareSud = new Gare("T" + (id++), "Gare Sud", fin.getX(), fin.getY(), Math.PI, 120, 400);
        reseau.ajouterTroncon(gareSud);
        reseau.connecterTroncon(gareSud, 5.0);
        fin = gareSud.getPointsConnexion().get(1);

        Aiguillage a8 = new Aiguillage("A8", 2, fin.getX() - 80, ySud, 0.0, 80, -HUITIEME_CERCLE);
        a8.setModeAutomatique(false); // Manuel : garage Ouest
        reseau.ajouterTroncon(a8);
        reseau.connecterTroncon(a8, 5.0);

        PointConnexion pGarOuest = a8.getPointsConnexion().get(2);
        Garage garageOuest = new Garage("T" + (id++), pGarOuest.getX(), pGarOuest.getY(), pGarOuest.getAngle(), 85, 1, 600);
        reseau.ajouterTroncon(garageOuest);
        reseau.connecterTroncon(garageOuest, 5.0);

        // 4. Côté Ouest : quart de cercle -> Gare Ouest -> quart de cercle (ferme sur A1)
        fin = a8.getPointsConnexion().get(0);
        for (int i = 0; i < 2; i++) {
            TronconCourbe c = new TronconCourbe("T" + (id++), fin.getX(), fin.getY(),
                    fin.getAngle(), rBoucle, HUITIEME_CERCLE);
            reseau.ajouterTroncon(c);
            reseau.connecterTroncon(c, 5.0);
            fin = c.getPointsConnexion().get(1);
        }

        Gare gareOuest = new Gare("T" + (id++), "Gare Ouest", fin.getX(), fin.getY(), fin.getAngle(), 180, 400);
        reseau.ajouterTroncon(gareOuest);
        reseau.connecterTroncon(gareOuest, 5.0);
        fin = gareOuest.getPointsConnexion().get(1);

        for (int i = 0; i < 2; i++) {
            TronconCourbe c = new TronconCourbe("T" + (id++), fin.getX(), fin.getY(),
                    fin.getAngle(), rBoucle, HUITIEME_CERCLE);
            reseau.ajouterTroncon(c);
            reseau.connecterTroncon(c, 5.0);
            fin = c.getPointsConnexion().get(1);
        }

        // 5. Trois voies d'évitement parallèles (Nord-Ouest, Nord-Est, Sud-Est)
        id = connecterEvitement(id, a1.getPointsConnexion().get(2), a2.getPointsConnexion().get(2), -HUITIEME_CERCLE);
        id = connecterEvitement(id, a3.getPointsConnexion().get(2), a4.getPointsConnexion().get(2), -HUITIEME_CERCLE);
        id = connecterEvitement(id, a6.getPointsConnexion().get(2), a5.getPointsConnexion().get(2), HUITIEME_CERCLE);

        compteurId = id;
        reseau.ajouterTrain(new Train("TR1", 120.0, gareNord, reseau));
        reseau.ajouterTrain(new Train("TR2", 95.0, gareNordEst, reseau));
        reseau.ajouterTrain(new Train("TR3", 75.0, gareEst, reseau));
        reseau.ajouterTrain(new Train("TR4", 60.0, gareSud, reseau));
        reseau.ajouterTrain(new Train("TR5", 105.0, gareOuest, reseau));
        reseau.ajouterTrain(new Train("TR6", 85.0, sudEst, reseau));
        compteurTrain = 7;
    }

    private int connecterEvitement(int id, PointConnexion pGauche, PointConnexion pDroite, double arc) {
        TronconCourbe cG = new TronconCourbe("T" + (id++), pGauche.getX(), pGauche.getY(),
                pGauche.getAngle(), 75, arc);
        reseau.ajouterTroncon(cG);
        reseau.connecterTroncon(cG, 5.0);

        TronconCourbe cD = new TronconCourbe("T" + (id++), pDroite.getX(), pDroite.getY(),
                pDroite.getAngle(), 75, -arc);
        reseau.ajouterTroncon(cD);
        reseau.connecterTroncon(cD, 5.0);

        PointConnexion gFin = cG.getPointsConnexion().get(1);
        PointConnexion dFin = cD.getPointsConnexion().get(1);
        double dist = Math.hypot(dFin.getX() - gFin.getX(), dFin.getY() - gFin.getY());
        double angle = Math.atan2(dFin.getY() - gFin.getY(), dFin.getX() - gFin.getX());
        TronconDroit droit = new TronconDroit("T" + (id++), gFin.getX(), gFin.getY(), angle, dist);
        reseau.ajouterTroncon(droit);
        reseau.connecterTroncon(droit, 5.0);
        return id;
    }

    private Troncon parserLigne(String[] parts) {
        if (parts.length < 2) {
            return null;
        }
        String type = parts[0];
        String id = parts[1];
        switch (type) {
            case "GARE":
                if (parts.length >= 8) {
                    return new Gare(id, parts[2],
                            Double.parseDouble(parts[3]),
                            Double.parseDouble(parts[4]),
                            Double.parseDouble(parts[5]),
                            Double.parseDouble(parts[6]),
                            Integer.parseInt(parts[7]));
                }
                break;
            case "GARAGE":
                if (parts.length >= 8) {
                    return new Garage(id,
                            Double.parseDouble(parts[2]),
                            Double.parseDouble(parts[3]),
                            Double.parseDouble(parts[4]),
                            Double.parseDouble(parts[5]),
                            Integer.parseInt(parts[6]),
                            Integer.parseInt(parts[7]));
                }
                break;
            case "DROIT":
                if (parts.length >= 6) {
                    return new TronconDroit(id,
                            Double.parseDouble(parts[2]),
                            Double.parseDouble(parts[3]),
                            Double.parseDouble(parts[4]),
                            Double.parseDouble(parts[5]));
                }
                break;
            case "COURBE":
                if (parts.length >= 7) {
                    return new TronconCourbe(id,
                            Double.parseDouble(parts[2]),
                            Double.parseDouble(parts[3]),
                            Double.parseDouble(parts[4]),
                            Double.parseDouble(parts[5]),
                            Double.parseDouble(parts[6]));
                }
                break;
            case "AIGUILLAGE":
                if (parts.length >= 9) {
                    Aiguillage a = new Aiguillage(id,
                            Integer.parseInt(parts[2]),
                            Double.parseDouble(parts[3]),
                            Double.parseDouble(parts[4]),
                            Double.parseDouble(parts[5]),
                            Double.parseDouble(parts[6]),
                            Double.parseDouble(parts[7]));
                    a.setPositionActive(Integer.parseInt(parts[8]));
                    return a;
                }
                break;
            default:
                return null;
        }
        return null;
    }
}
