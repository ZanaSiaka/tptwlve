package train.vue;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import train.controle.ControleurReseau;
import train.controle.ModeOutil;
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
 * Zone de dessin interactive du réseau ferroviaire et des trains (lecture seule du modèle).
 */
public class PanneauReseau extends JPanel {

    private static final Color COULEUR_FOND = new Color(248, 250, 252);
    private static final Color COULEUR_GRILLE = new Color(226, 232, 240);
    private static final Color COULEUR_BALLAST = new Color(226, 232, 240);
    private static final Color COULEUR_TRAVERSES = new Color(148, 163, 184);
    private static final Color COULEUR_VOIE = new Color(30, 41, 59);
    private static final Color COULEUR_INACTIVE = new Color(148, 163, 184);
    private static final Color COULEUR_APERCU = new Color(37, 99, 235, 160);
    private static final Color COULEUR_LIBRE = new Color(234, 88, 12);
    private static final Color COULEUR_CONNECTE = new Color(22, 163, 74);

    private static final Stroke STROKE_BALLAST = new BasicStroke(14.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);
    private static final Stroke STROKE_TRAVERSES = new BasicStroke(10.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
            10.0f, new float[] { 3.0f, 9.0f }, 0.0f);
    private static final Stroke STROKE_RAIL = new BasicStroke(3.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);

    private final Reseau reseau;
    private final ControleurReseau controleurReseau;
    private double sourisX = -1;
    private double sourisY = -1;
    private boolean enGlisser = false;
    private double glisserDepartX = -1;
    private double glisserDepartY = -1;
    private Train trainSelectionne;
    private Consumer<Train> onTrainSelectionne;
    private Runnable onReseauModifie;

    public PanneauReseau(Reseau reseau, ControleurReseau controleurReseau) {
        this.reseau = reseau;
        this.controleurReseau = controleurReseau;
        setBackground(COULEUR_FOND);

        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e) && controleurReseau.estOutilPoseTroncon()) {
                    enGlisser = true;
                    glisserDepartX = e.getX();
                    glisserDepartY = e.getY();
                    sourisX = e.getX();
                    sourisY = e.getY();
                    rafraichir();
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                sourisX = e.getX();
                sourisY = e.getY();
                if (enGlisser) {
                    rafraichir();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    controleurReseau.inverserSensCourbe();
                    rafraichir();
                    return;
                }
                if (enGlisser) {
                    enGlisser = false;
                    double dist = Math.hypot(e.getX() - glisserDepartX, e.getY() - glisserDepartY);
                    if (dist >= 15.0) {
                        controleurReseau.poserTronconGlisse(glisserDepartX, glisserDepartY, e.getX(), e.getY());
                    } else {
                        controleurReseau.gererClic(glisserDepartX, glisserDepartY);
                    }
                    if (onReseauModifie != null) {
                        onReseauModifie.run();
                    }
                    rafraichir();
                    return;
                }
                if (controleurReseau.getOutilActif() == ModeOutil.SELECTION) {
                    Train clique = trouverTrainProche(e.getX(), e.getY());
                    if (clique != null) {
                        trainSelectionne = clique;
                        if (onTrainSelectionne != null) {
                            onTrainSelectionne.accept(clique);
                        }
                        rafraichir();
                        return;
                    }
                }
                controleurReseau.gererClic(e.getX(), e.getY());
                if (onReseauModifie != null) {
                    onReseauModifie.run();
                }
                rafraichir();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                sourisX = e.getX();
                sourisY = e.getY();
                mettreAJourCurseur();
                rafraichir();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                sourisX = -1;
                sourisY = -1;
                setCursor(Cursor.getDefaultCursor());
                rafraichir();
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                controleurReseau.pivoter(e.getWheelRotation());
                rafraichir();
            }
        };

        addMouseListener(souris);
        addMouseMotionListener(souris);
        addMouseWheelListener(souris);
    }

    public void setOnTrainSelectionne(Consumer<Train> onTrainSelectionne) {
        this.onTrainSelectionne = onTrainSelectionne;
    }

    public void setOnReseauModifie(Runnable onReseauModifie) {
        this.onReseauModifie = onReseauModifie;
    }

    public void setTrainSelectionne(Train train) {
        this.trainSelectionne = train;
        rafraichir();
    }

    public void rafraichir() {
        repaint();
    }

    private void mettreAJourCurseur() {
        ModeOutil outil = controleurReseau.getOutilActif();
        if (outil == ModeOutil.SELECTION) {
            boolean survoleInteractif = trouverTrainProche(sourisX, sourisY) != null
                    || estProcheAiguillage(sourisX, sourisY);
            setCursor(Cursor.getPredefinedCursor(survoleInteractif ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        } else {
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        }
    }

    private Train trouverTrainProche(double x, double y) {
        for (Train t : reseau.getTrains()) {
            double[] c = t.getCoordonnees();
            if (Math.hypot(c[0] - x, c[1] - y) <= 18.0) {
                return t;
            }
        }
        return null;
    }

    private boolean estProcheAiguillage(double x, double y) {
        for (Troncon t : reseau.getTroncons()) {
            if (t instanceof Aiguillage) {
                for (PointConnexion p : t.getPointsConnexion()) {
                    if (p.estProcheDe(x, y, ControleurReseau.RAYON_AIMANT)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        dessinerGrille(g2);

        // Raccords continus de ballast aux points connectés (supprime tout décalage d'angle)
        for (Troncon troncon : reseau.getTroncons()) {
            for (PointConnexion p : troncon.getPointsConnexion()) {
                if (p.getTronconConnecte() != null) {
                    g2.setColor(COULEUR_BALLAST);
                    g2.fill(new Ellipse2D.Double(p.getX() - 7.0, p.getY() - 7.0, 14.0, 14.0));
                }
            }
        }

        // Dessin des tronçons du réseau
        for (Troncon troncon : reseau.getTroncons()) {
            dessinerTroncon(g2, troncon, false);
        }

        // Raccords continus des rails aux points connectés + repères sur les extrémités libres
        for (Troncon troncon : reseau.getTroncons()) {
            boolean cantonOccupe = troncon.getCanton() != null && !troncon.getCanton().estLibre();
            Color couleurRail = cantonOccupe ? COULEUR_LIBRE : COULEUR_VOIE;
            for (PointConnexion p : troncon.getPointsConnexion()) {
                if (p.getTronconConnecte() != null) {
                    g2.setColor(couleurRail);
                    g2.fill(new Ellipse2D.Double(p.getX() - 1.9, p.getY() - 1.9, 3.8, 3.8));
                } else {
                    g2.setColor(COULEUR_LIBRE);
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.draw(new Ellipse2D.Double(p.getX() - 4, p.getY() - 4, 8, 8));
                }
            }
        }

        // Anneau d'aimantation si proche d'un point libre
        if (sourisX >= 0 && sourisY >= 0 && controleurReseau.calculerApercu(sourisX, sourisY) != null) {
            PointConnexion proche = reseau.trouverPointProche(sourisX, sourisY, ControleurReseau.RAYON_AIMANT);
            if (proche != null && proche.getTronconConnecte() == null) {
                g2.setColor(new Color(37, 99, 235, 180));
                g2.setStroke(new BasicStroke(2.0f));
                g2.draw(new Ellipse2D.Double(proche.getX() - 9, proche.getY() - 9, 18, 18));
            }
        }

        // Dessin des trains
        for (Train train : reseau.getTrains()) {
            dessinerTrain(g2, train);
        }

        // Aperçu sous la souris (simple survol ou glisser-déposer)
        if (sourisX >= 0 && sourisY >= 0) {
            if (enGlisser && Math.hypot(sourisX - glisserDepartX, sourisY - glisserDepartY) >= 15.0) {
                Troncon apercuGlisse = controleurReseau.calculerApercuGlisse(
                        glisserDepartX, glisserDepartY, sourisX, sourisY);
                if (apercuGlisse != null) {
                    dessinerTroncon(g2, apercuGlisse, true);
                    dessinerBadgeLongueur(g2, apercuGlisse.getLongueur(), sourisX, sourisY);
                }
            } else {
                Troncon apercu = controleurReseau.calculerApercu(sourisX, sourisY);
                if (apercu != null) {
                    dessinerTroncon(g2, apercu, true);
                }
            }
        }

        dessinerAideBas(g2);
    }

    private void dessinerGrille(Graphics2D g2) {
        g2.setColor(COULEUR_GRILLE);
        for (int x = 0; x < getWidth(); x += 40) {
            g2.drawLine(x, 0, x, getHeight());
        }
        for (int y = 0; y < getHeight(); y += 40) {
            g2.drawLine(0, y, getWidth(), y);
        }
    }

    private void dessinerAideBas(Graphics2D g2) {
        String texte = "Clic ou Glisser-déposer : poser/étirer voie  |  Molette (R) : pivoter 45°  |  Clic droit (I) : inverser";
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        int largeur = g2.getFontMetrics().stringWidth(texte) + 20;
        g2.setColor(new Color(255, 255, 255, 220));
        g2.fill(new RoundRectangle2D.Double(10, getHeight() - 32, largeur, 22, 10, 10));
        g2.setColor(new Color(203, 213, 225));
        g2.draw(new RoundRectangle2D.Double(10, getHeight() - 32, largeur, 22, 10, 10));
        g2.setColor(new Color(71, 85, 105));
        g2.drawString(texte, 20, getHeight() - 17);
    }

    private void dessinerBadgeLongueur(Graphics2D g2, double longueur, double x, double y) {
        String libelle = Math.round(longueur) + " px";
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        int w = g2.getFontMetrics().stringWidth(libelle) + 12;
        int bx = (int) x + 12;
        int by = (int) y - 24;
        g2.setColor(new Color(30, 41, 59, 220));
        g2.fill(new RoundRectangle2D.Double(bx, by, w, 20, 8, 8));
        g2.setColor(Color.WHITE);
        g2.drawString(libelle, bx + 6, by + 14);
    }

    private void dessinerVoieAvecTraverses(Graphics2D g2, Shape forme, Color couleurRail, boolean apercu) {
        if (!apercu) {
            g2.setStroke(STROKE_BALLAST);
            g2.setColor(COULEUR_BALLAST);
            g2.draw(forme);

            g2.setStroke(STROKE_TRAVERSES);
            g2.setColor(COULEUR_TRAVERSES);
            g2.draw(forme);
        }
        g2.setStroke(STROKE_RAIL);
        g2.setColor(couleurRail);
        g2.draw(forme);
    }

    private void dessinerTroncon(Graphics2D g2, Troncon troncon, boolean apercu) {
        Stroke ancienStroke = g2.getStroke();
        boolean cantonOccupe = !apercu && troncon.getCanton() != null && !troncon.getCanton().estLibre();
        Color couleurRail = apercu ? COULEUR_APERCU : (cantonOccupe ? COULEUR_LIBRE : COULEUR_VOIE);

        if (troncon instanceof Gare) {
            dessinerGare(g2, (Gare) troncon, couleurRail, apercu);
        } else if (troncon instanceof Garage) {
            dessinerGarage(g2, (Garage) troncon, couleurRail, apercu);
        } else if (troncon instanceof TronconDroit) {
            List<PointConnexion> pts = troncon.getPointsConnexion();
            if (pts.size() >= 2) {
                Shape ligne = new Line2D.Double(pts.get(0).getX(), pts.get(0).getY(),
                        pts.get(1).getX(), pts.get(1).getY());
                dessinerVoieAvecTraverses(g2, ligne, couleurRail, apercu);
            }
        } else if (troncon instanceof TronconCourbe) {
            dessinerCourbe(g2, (TronconCourbe) troncon, couleurRail, apercu);
        } else if (troncon instanceof Aiguillage) {
            dessinerAiguillage(g2, (Aiguillage) troncon, couleurRail, apercu);
        }

        g2.setStroke(ancienStroke);
    }

    private void dessinerGare(Graphics2D g2, Gare gare, Color couleurRail, boolean apercu) {
        List<PointConnexion> pts = gare.getPointsConnexion();
        if (pts.size() < 2) {
            return;
        }
        PointConnexion p0 = pts.get(0);
        PointConnexion p1 = pts.get(1);
        dessinerVoieAvecTraverses(g2, new Line2D.Double(p0.getX(), p0.getY(), p1.getX(), p1.getY()),
                couleurRail, apercu);

        AffineTransform ancien = g2.getTransform();
        g2.translate(p0.getX(), p0.getY());
        g2.rotate(gare.getAngle());
        g2.setColor(apercu ? COULEUR_APERCU : new Color(37, 99, 235, 200));
        g2.fill(new RoundRectangle2D.Double(8, -18, gare.getLongueur() - 16, 9, 4, 4));
        g2.setTransform(ancien);
        if (!apercu) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(new Color(30, 64, 175));
            g2.drawString(gare.getNom(), (int) ((p0.getX() + p1.getX()) / 2) - 28,
                    (int) ((p0.getY() + p1.getY()) / 2) - 22);
        }
    }

    private void dessinerGarage(Graphics2D g2, Garage garage, Color couleurRail, boolean apercu) {
        List<PointConnexion> pts = garage.getPointsConnexion();
        if (pts.size() < 2) {
            return;
        }
        PointConnexion p0 = pts.get(0);
        PointConnexion p1 = pts.get(1);
        dessinerVoieAvecTraverses(g2, new Line2D.Double(p0.getX(), p0.getY(), p1.getX(), p1.getY()),
                couleurRail, apercu);

        AffineTransform ancien = g2.getTransform();
        g2.translate(p0.getX(), p0.getY());
        g2.rotate(garage.getAngle());
        g2.setColor(apercu ? COULEUR_APERCU : new Color(100, 116, 139, 160));
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(new RoundRectangle2D.Double(6, -13, garage.getLongueur() - 12, 26, 6, 6));
        g2.setTransform(ancien);
        if (!apercu) {
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.setColor(new Color(71, 85, 105));
            g2.drawString("Garage", (int) ((p0.getX() + p1.getX()) / 2) - 18,
                    (int) ((p0.getY() + p1.getY()) / 2) + 25);
        }
    }

    private void dessinerCourbe(Graphics2D g2, TronconCourbe c, Color couleurRail, boolean apercu) {
        double r = c.getRayon();
        double cx = c.getCentreX();
        double cy = c.getCentreY();
        double offset = (c.getAngleArc() >= 0) ? 90.0 : -90.0;
        double startDeg = offset - Math.toDegrees(c.getAngleDepart());
        double extentDeg = -Math.toDegrees(c.getAngleArc());
        Shape arc = new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, startDeg, extentDeg, Arc2D.OPEN);
        dessinerVoieAvecTraverses(g2, arc, couleurRail, apercu);
    }

    private void dessinerAiguillage(Graphics2D g2, Aiguillage a, Color couleurRail, boolean apercu) {
        List<PointConnexion> pts = a.getPointsConnexion();
        if (pts.isEmpty()) {
            return;
        }
        PointConnexion origine = pts.get(0);
        int brancheActive = a.getPositionActive() + 1;

        for (int i = 1; i < pts.size(); i++) {
            if (i == brancheActive) {
                continue;
            }
            Shape branche = new Line2D.Double(origine.getX(), origine.getY(), pts.get(i).getX(), pts.get(i).getY());
            if (!apercu) {
                g2.setStroke(STROKE_BALLAST);
                g2.setColor(COULEUR_BALLAST);
                g2.draw(branche);
            }
            g2.setColor(apercu ? COULEUR_APERCU : COULEUR_INACTIVE);
            g2.setStroke(STROKE_RAIL);
            g2.draw(branche);
        }

        if (brancheActive < pts.size()) {
            PointConnexion active = pts.get(brancheActive);
            dessinerVoieAvecTraverses(g2,
                    new Line2D.Double(origine.getX(), origine.getY(), active.getX(), active.getY()),
                    apercu ? COULEUR_APERCU : new Color(15, 118, 110), apercu);
        }

        if (!apercu) {
            g2.setColor(a.estModeAutomatique() ? new Color(37, 99, 235) : new Color(15, 118, 110));
            g2.fill(new Ellipse2D.Double(origine.getX() - 7, origine.getY() - 7, 14, 14));
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(origine.getX() - 2.5, origine.getY() - 2.5, 5, 5));
        }
    }

    private void dessinerTrain(Graphics2D g2, Train train) {
        double[] pos = train.getCoordonnees();
        double x = pos[0];
        double y = pos[1];
        double angle = pos[2];

        AffineTransform ancien = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(angle);

        boolean enAttente = train.estEnAttenteCanton();
        boolean ralenti = train.estEnRalentissementAnticipe();
        boolean selectionne = (train == trainSelectionne);

        if (selectionne) {
            g2.setColor(new Color(37, 99, 235, 110));
            g2.fill(new RoundRectangle2D.Double(-17, -11, 34, 22, 8, 8));
        }

        if (ralenti && !enAttente) {
            g2.setColor(new Color(245, 158, 11, 95));
            g2.fill(new Ellipse2D.Double(8, -12, 34, 24));
        }

        Color couleurCorps = enAttente
                ? COULEUR_LIBRE
                : (ralenti ? new Color(217, 119, 6) : new Color(220, 38, 38));
        g2.setColor(couleurCorps);
        g2.fill(new RoundRectangle2D.Double(-14, -7, 28, 14, 6, 6));
        g2.setColor(new Color(254, 240, 138));
        g2.fill(new Ellipse2D.Double(8, -3, 4, 6));

        g2.setTransform(ancien);
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(new Color(15, 23, 42));
        String etat = enAttente ? " [attente]" : (ralenti ? " [ralenti]" : "");
        g2.drawString(train.getId() + etat, (int) x - 14, (int) y - 12);
    }
}
