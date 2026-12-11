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
import train.modele.PlanHoraire;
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

    public static final double RAYON_AIMANT = 20.0;
    public static final double LONGUEUR_DEFAUT = 80.0;
    public static final double RAYON_COURBE_DEFAUT = 100.0;
    public static final double HUITIEME_CERCLE = Math.PI / 4.0;

    private final Reseau reseau;
    private ModeOutil outilActif;
    private double angleCourant;
    private int sensCourbe;
    private int compteurId;
    private int compteurAiguillage;
    private int compteurTrain;
    private ControleurSimulation simulation;

    public ControleurReseau(Reseau reseau) {
        this.reseau = reseau;
        this.outilActif = ModeOutil.SELECTION;
        this.angleCourant = 0.0;
        this.sensCourbe = 1;
        this.compteurId = 1;
        this.compteurAiguillage = 1;
        this.compteurTrain = 1;
    }

    /** Donne accès à la simulation, pour lancer les trains ajoutés en cours de route. */
    public void setControleurSimulation(ControleurSimulation simulation) {
        this.simulation = simulation;
    }

    private boolean simulationEnCours() {
        return simulation != null && simulation.estEnCours();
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
        if (outilActif != ModeOutil.TRONCON_DROIT
                && outilActif != ModeOutil.TRONCON_COURBE
                && outilActif != ModeOutil.AIGUILLAGE_2X1
                && outilActif != ModeOutil.AIGUILLAGE_3X1
                && outilActif != ModeOutil.AIGUILLAGE_4X1
                && outilActif != ModeOutil.GARE
                && outilActif != ModeOutil.GARAGE) {
            return null;
        }
        return construireTroncon("apercu", x, y);
    }

    /**
     * Traite un clic sur le plan avec l'outil actif.
     *
     * @return un message à afficher à l'utilisateur, ou null
     */
    public String gererClic(double x, double y) {
        switch (outilActif) {
            case SELECTION:
                return basculerAiguillageProche(x, y);
            case SUPPRIMER:
                if (simulationEnCours()) {
                    return "Mettez la simulation en pause pour modifier les voies";
                }
                supprimerTronconProche(x, y);
                return null;
            case TRONCON_DROIT:
            case TRONCON_COURBE:
            case AIGUILLAGE_2X1:
            case AIGUILLAGE_3X1:
            case AIGUILLAGE_4X1:
            case GARE:
            case GARAGE:
                if (simulationEnCours()) {
                    return "Mettez la simulation en pause pour modifier les voies";
                }
                boolean estAiguillage = outilActif == ModeOutil.AIGUILLAGE_2X1
                        || outilActif == ModeOutil.AIGUILLAGE_3X1 || outilActif == ModeOutil.AIGUILLAGE_4X1;
                String id = estAiguillage ? "A" + (compteurAiguillage++) : "T" + (compteurId++);
                Troncon nouveau = construireTroncon(id, x, y);
                if (nouveau != null) {
                    reseau.ajouterTroncon(nouveau);
                    reseau.connecterTroncon(nouveau, RAYON_AIMANT);
                }
                return null;
            case TRAIN:
                return ajouterTrainProche(x, y);
            default:
                return null;
        }
    }

    private String ajouterTrainProche(double x, double y) {
        Troncon cible = trouverTronconProche(x, y, RAYON_AIMANT * 2);
        if (cible == null) {
            return "Cliquez sur une voie pour y poser un train";
        }
        Train train = new Train("TR" + (compteurTrain++), PlanHoraire.omnibus(90.0), cible, true, reseau);
        reseau.ajouterTrain(train);
        if (simulationEnCours()) {
            simulation.lancerTrain(train);
        }
        return "Train " + train.getId() + " ajouté (omnibus)";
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

        switch (outilActif) {
            case TRONCON_DROIT:
                return new TronconDroit(id, px, py, angle, LONGUEUR_DEFAUT);
            case TRONCON_COURBE:
                return new TronconCourbe(id, px, py, angle, RAYON_COURBE_DEFAUT, sensCourbe * HUITIEME_CERCLE);
            case AIGUILLAGE_2X1:
                return new Aiguillage(id, 2, px, py, angle, LONGUEUR_DEFAUT, sensCourbe * HUITIEME_CERCLE);
            case AIGUILLAGE_3X1:
                return new Aiguillage(id, 3, px, py, angle, LONGUEUR_DEFAUT, HUITIEME_CERCLE);
            case AIGUILLAGE_4X1:
                return new Aiguillage(id, 4, px, py, angle, LONGUEUR_DEFAUT, Math.PI / 6.0);
            case GARE:
                return new Gare(id, "Gare " + id, px, py, angle, LONGUEUR_DEFAUT, 800);
            case GARAGE:
                return new Garage(id, px, py, angle, LONGUEUR_DEFAUT, 1, 1200);
            default:
                return null;
        }
    }

    private String basculerAiguillageProche(double x, double y) {
        Troncon cible = trouverTronconProche(x, y, RAYON_AIMANT);
        if (!(cible instanceof Aiguillage)) {
            return null;
        }
        return basculer((Aiguillage) cible);
    }

    /** Bascule un aiguillage via le poste de circulation (refusé s'il est réservé par un train). */
    public String basculer(Aiguillage aiguillage) {
        if (reseau.getPoste().basculer(aiguillage)) {
            return aiguillage.getId() + " : voie " + (aiguillage.getPositionActive() + 1) + "/" + aiguillage.getNbEntrees();
        }
        Train occupant = aiguillage.getCanton().getOccupant();
        return aiguillage.getId() + " est verrouillé : réservé par " + (occupant == null ? "un train" : occupant.getId());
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
        compteurAiguillage = 1;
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
                    if (t instanceof Aiguillage) {
                        compteurAiguillage++;
                    } else {
                        compteurId++;
                    }
                }
            }
        }
    }

    public void effacerTout() {
        reseau.vider();
        compteurId = 1;
        compteurAiguillage = 1;
        compteurTrain = 1;
    }

    /**
     * Construit le réseau de démonstration : un ovale avec deux évitements, deux gares,
     * un garage de réparation et trois trains (direct, omnibus cadencé, fret).
     */
    public void chargerReseauDemo() {
        effacerTout();
        FabriqueReseau fabrique = FabriqueReseau.construireDemo(reseau);
        compteurId = fabrique.getProchainNumeroTroncon();
        compteurAiguillage = fabrique.getProchainNumeroAiguillage();
        compteurTrain = 1;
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
