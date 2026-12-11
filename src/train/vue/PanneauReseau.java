package train.vue;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import train.controle.ControleurReseau;
import train.controle.ControleurSimulation;
import train.controle.ModeOutil;
import train.modele.Aiguillage;
import train.modele.Canton;
import train.modele.Garage;
import train.modele.Gare;
import train.modele.PointConnexion;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;
import train.modele.TronconCourbe;
import train.modele.TronconDroit;

/**
 * Plan interactif du réseau (lecture seule du modèle).
 * <p>
 * Le rendu reprend les conventions d'un TCO (tableau de contrôle optique) de poste d'aiguillage :
 * fond noir, voie libre grise, itinéraire tracé (réservé d'avance) en blanc, zone occupée en rouge,
 * joints isolants entre cantons, signaux aux aiguillages, et une case de numéro pour chaque train.
 * Les liens d'anticipation relient un train qui ralentit au train qui le gêne.
 * Navigation : glisser pour déplacer la vue, molette pour zoomer (ou pivoter en mode construction).
 */
public class PanneauReseau extends JPanel {

    private static final Stroke STROKE_VOIE = new BasicStroke(4.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
    private static final Stroke STROKE_VOIE_INACTIVE = new BasicStroke(2.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);

    private final Reseau reseau;
    private final ControleurReseau controleurReseau;
    private ControleurSimulation controleurSimulation;

    // Vue : écran = monde * echelle + decalage
    private double echelle = 1.0;
    private double decalageX = 0.0;
    private double decalageY = 0.0;
    private boolean vueAjustee = false;

    private double sourisX = Double.NaN;
    private double sourisY = Double.NaN;
    private Point debutGlisser;
    private boolean aGlisse;

    private Train trainSelectionne;
    private Consumer<Train> onTrainSelectionne;
    private Runnable onReseauModifie;

    private String message;
    private long finMessage;

    public PanneauReseau(Reseau reseau, ControleurReseau controleurReseau) {
        this.reseau = reseau;
        this.controleurReseau = controleurReseau;
        setBackground(Theme.FOND_PLAN);
        setOpaque(true);

        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                debutGlisser = e.getPoint();
                aGlisse = false;
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (debutGlisser == null) {
                    return;
                }
                boolean peutGlisser = controleurReseau.getOutilActif() == ModeOutil.SELECTION
                        || SwingUtilities.isMiddleMouseButton(e) || e.isShiftDown();
                if (!peutGlisser) {
                    return;
                }
                int dx = e.getX() - debutGlisser.x;
                int dy = e.getY() - debutGlisser.y;
                if (aGlisse || Math.abs(dx) + Math.abs(dy) > 4) {
                    aGlisse = true;
                    decalageX += dx;
                    decalageY += dy;
                    debutGlisser = e.getPoint();
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (aGlisse) {
                    aGlisse = false;
                    debutGlisser = null;
                    mettreAJourCurseur();
                    return;
                }
                debutGlisser = null;
                gererClic(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Point2D m = versMonde(e.getX(), e.getY());
                sourisX = m.getX();
                sourisY = m.getY();
                mettreAJourCurseur();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                sourisX = Double.NaN;
                sourisY = Double.NaN;
                setCursor(Cursor.getDefaultCursor());
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                boolean zoom = controleurReseau.getOutilActif() == ModeOutil.SELECTION
                        || controleurReseau.getOutilActif() == ModeOutil.TRAIN
                        || controleurReseau.getOutilActif() == ModeOutil.SUPPRIMER
                        || (e.getModifiersEx() & (InputEvent.CTRL_DOWN_MASK | InputEvent.META_DOWN_MASK
                        | InputEvent.SHIFT_DOWN_MASK)) != 0;
                if (zoom) {
                    zoomer(Math.pow(1.1, -e.getPreciseWheelRotation()), e.getX(), e.getY());
                } else {
                    controleurReseau.pivoter(e.getWheelRotation() > 0 ? 1 : -1);
                }
                repaint();
            }
        };

        addMouseListener(souris);
        addMouseMotionListener(souris);
        addMouseWheelListener(souris);
    }

    private void gererClic(MouseEvent e) {
        if (SwingUtilities.isRightMouseButton(e) || e.isControlDown() && e.getButton() == MouseEvent.BUTTON1
                && controleurReseau.getOutilActif() != ModeOutil.SELECTION) {
            controleurReseau.inverserSensCourbe();
            repaint();
            return;
        }
        Point2D m = versMonde(e.getX(), e.getY());
        if (controleurReseau.getOutilActif() == ModeOutil.SELECTION) {
            Train clique = trouverTrainProche(m.getX(), m.getY());
            if (clique != null) {
                trainSelectionne = clique;
                if (onTrainSelectionne != null) {
                    onTrainSelectionne.accept(clique);
                }
                repaint();
                return;
            }
        }
        String retour = controleurReseau.gererClic(m.getX(), m.getY());
        if (retour != null) {
            afficherMessage(retour);
        }
        if (onReseauModifie != null) {
            onReseauModifie.run();
        }
        repaint();
    }

    // ------------------------------------------------------------------
    // API
    // ------------------------------------------------------------------

    public void setControleurSimulation(ControleurSimulation controleurSimulation) {
        this.controleurSimulation = controleurSimulation;
    }

    public void setOnTrainSelectionne(Consumer<Train> onTrainSelectionne) {
        this.onTrainSelectionne = onTrainSelectionne;
    }

    public void setOnReseauModifie(Runnable onReseauModifie) {
        this.onReseauModifie = onReseauModifie;
    }

    public void setTrainSelectionne(Train train) {
        this.trainSelectionne = train;
        repaint();
    }

    public void rafraichir() {
        repaint();
    }

    public void afficherMessage(String texte) {
        this.message = texte;
        this.finMessage = System.currentTimeMillis() + 2800;
        repaint();
    }

    /** Cadre la vue sur l'ensemble du réseau. */
    public void ajusterVue() {
        if (getWidth() <= 0 || getHeight() <= 0) {
            vueAjustee = false;
            return;
        }
        Rectangle2D boite = null;
        for (Troncon t : reseau.getTroncons()) {
            Rectangle2D b = formeTroncon(t).getBounds2D();
            boite = (boite == null) ? b : boite.createUnion(b);
        }
        if (boite == null) {
            echelle = 1.0;
            decalageX = 0;
            decalageY = 0;
        } else {
            double margeX = 70;
            double margeY = 100;
            double ex = (getWidth() - 2 * margeX) / Math.max(1, boite.getWidth());
            double ey = (getHeight() - 2 * margeY) / Math.max(1, boite.getHeight());
            echelle = Math.max(0.3, Math.min(1.8, Math.min(ex, ey)));
            decalageX = getWidth() / 2.0 - boite.getCenterX() * echelle;
            decalageY = getHeight() / 2.0 - boite.getCenterY() * echelle;
        }
        vueAjustee = true;
        repaint();
    }

    private void zoomer(double facteur, double ex, double ey) {
        double nouvelle = Math.max(0.25, Math.min(4.0, echelle * facteur));
        facteur = nouvelle / echelle;
        decalageX = ex - (ex - decalageX) * facteur;
        decalageY = ey - (ey - decalageY) * facteur;
        echelle = nouvelle;
    }

    private Point2D versMonde(double ex, double ey) {
        return new Point2D.Double((ex - decalageX) / echelle, (ey - decalageY) / echelle);
    }

    private Point2D versEcran(double mx, double my) {
        return new Point2D.Double(mx * echelle + decalageX, my * echelle + decalageY);
    }

    private boolean simulationEnCours() {
        return controleurSimulation != null && controleurSimulation.estEnCours();
    }

    private void mettreAJourCurseur() {
        ModeOutil outil = controleurReseau.getOutilActif();
        if (outil == ModeOutil.SELECTION) {
            boolean interactif = !Double.isNaN(sourisX)
                    && (trouverTrainProche(sourisX, sourisY) != null || estProcheAiguillage(sourisX, sourisY));
            setCursor(Cursor.getPredefinedCursor(interactif ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        } else {
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        }
    }

    private Train trouverTrainProche(double x, double y) {
        for (Train t : reseau.getTrains()) {
            double[] c = t.getCoordonnees();
            if (Math.hypot(c[0] - x, c[1] - y) <= 22.0) {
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

    // ------------------------------------------------------------------
    // Formes
    // ------------------------------------------------------------------

    private static Shape formeTroncon(Troncon t) {
        if (t instanceof TronconCourbe) {
            return formeCourbe((TronconCourbe) t);
        }
        if (t instanceof Aiguillage) {
            Path2D p = new Path2D.Double();
            List<PointConnexion> pts = t.getPointsConnexion();
            for (int i = 1; i < pts.size(); i++) {
                p.append(new Line2D.Double(pts.get(0).getX(), pts.get(0).getY(), pts.get(i).getX(), pts.get(i).getY()), false);
            }
            return p;
        }
        List<PointConnexion> pts = t.getPointsConnexion();
        return new Line2D.Double(pts.get(0).getX(), pts.get(0).getY(), pts.get(1).getX(), pts.get(1).getY());
    }

    private static Shape formeCourbe(TronconCourbe c) {
        double r = c.getRayon();
        double offset = (c.getAngleArc() >= 0) ? 90.0 : -90.0;
        double debut = offset - Math.toDegrees(c.getAngleDepart());
        double etendue = -Math.toDegrees(c.getAngleArc());
        return new Arc2D.Double(c.getCentreX() - r, c.getCentreY() - r, 2 * r, 2 * r, debut, etendue, Arc2D.OPEN);
    }

    private static Shape brancheAiguillage(Aiguillage a, int index) {
        List<PointConnexion> pts = a.getPointsConnexion();
        return new Line2D.Double(pts.get(0).getX(), pts.get(0).getY(), pts.get(index).getX(), pts.get(index).getY());
    }

    // ------------------------------------------------------------------
    // Dessin (conventions d'un TCO : voie grise, itinéraire tracé blanc, zone occupée rouge)
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        if (!vueAjustee) {
            ajusterVue();
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.lisser(g2);
        long maintenant = System.currentTimeMillis();

        g2.setColor(Theme.FOND_PLAN);
        g2.fillRect(0, 0, getWidth(), getHeight());

        AffineTransform ecran = g2.getTransform();
        g2.translate(decalageX, decalageY);
        g2.scale(echelle, echelle);

        dessinerGrille(g2);

        List<Troncon> troncons = reseau.getTroncons();
        for (Troncon t : troncons) {
            if (t instanceof Garage) {
                dessinerAtelier(g2, (Garage) t);
            } else if (t instanceof Gare) {
                dessinerQuai(g2, (Gare) t);
            }
        }
        for (Troncon t : troncons) {
            dessinerVoie(g2, t);
        }
        dessinerReservations(g2);
        dessinerJoints(g2);
        for (Troncon t : troncons) {
            if (t instanceof Aiguillage) {
                dessinerSignaux(g2, (Aiguillage) t);
            }
        }
        if (!simulationEnCours()) {
            dessinerPointsConnexion(g2);
        }
        dessinerApercu(g2);
        dessinerLiensAnticipation(g2);
        for (Train train : reseau.getTrains()) {
            dessinerTrain(g2, train, maintenant);
        }

        g2.setTransform(ecran);
        dessinerEtiquettesGares(g2);
        dessinerEtiquettesAiguillages(g2);
        for (Train train : reseau.getTrains()) {
            dessinerCaseTrain(g2, train);
        }
        dessinerLegende(g2);
        dessinerHorloge(g2);
        dessinerBarreEtat(g2, maintenant);
        if (troncons.isEmpty()) {
            dessinerPlanVide(g2);
        }
        g2.dispose();
    }

    /** Quadrillage très discret, seulement en construction. */
    private void dessinerGrille(Graphics2D g2) {
        if (simulationEnCours()) {
            return;
        }
        Point2D hautGauche = versMonde(0, 0);
        Point2D basDroit = versMonde(getWidth(), getHeight());
        double pas = 40;
        double x0 = Math.floor(hautGauche.getX() / pas) * pas;
        double y0 = Math.floor(hautGauche.getY() / pas) * pas;
        g2.setColor(new Color(24, 26, 28));
        double r = 0.9 / echelle;
        for (double x = x0; x <= basDroit.getX(); x += pas) {
            for (double y = y0; y <= basDroit.getY(); y += pas) {
                g2.fill(new Rectangle2D.Double(x - r, y - r, 2 * r, 2 * r));
            }
        }
    }

    private void dessinerVoie(Graphics2D g2, Troncon t) {
        g2.setStroke(STROKE_VOIE);
        if (t instanceof Aiguillage) {
            Aiguillage a = (Aiguillage) t;
            int active = a.getPositionActive() + 1;
            // Branches non données : grisées et plus fines, comme une aiguille hors contrôle
            g2.setStroke(STROKE_VOIE_INACTIVE);
            g2.setColor(Theme.VOIE_INACTIVE);
            for (int i = 1; i < a.getPointsConnexion().size(); i++) {
                if (i != active) {
                    g2.draw(brancheAiguillage(a, i));
                }
            }
            g2.setStroke(STROKE_VOIE);
            g2.setColor(Theme.VOIE_LIBRE);
            if (active < a.getPointsConnexion().size()) {
                g2.draw(brancheAiguillage(a, active));
            }
            return;
        }
        g2.setColor(Theme.VOIE_LIBRE);
        g2.draw(formeTroncon(t));
    }

    /**
     * Zones occupées en rouge (le train y est), itinéraires tracés en blanc (réservés d'avance).
     */
    private void dessinerReservations(Graphics2D g2) {
        g2.setStroke(STROKE_VOIE);
        for (Canton canton : reseau.getCantons()) {
            Train occupant = canton.getOccupant();
            if (occupant == null) {
                continue;
            }
            Troncon ou = occupant.getTronconActuel();
            boolean present = ou != null && ou.getCanton() == canton;
            g2.setColor(present ? Theme.OCCUPEE : Theme.ITINERAIRE);
            for (Troncon t : canton.getTroncons()) {
                Shape forme = (t instanceof Aiguillage)
                        ? brancheAiguillage((Aiguillage) t, ((Aiguillage) t).getPositionActive() + 1)
                        : formeTroncon(t);
                g2.draw(forme);
            }
        }
    }

    /** Joints isolants : une coupure noire là où l'on change de canton. */
    private void dessinerJoints(Graphics2D g2) {
        g2.setStroke(new BasicStroke(2.2f));
        g2.setColor(Theme.FOND_PLAN);
        for (Troncon t : reseau.getTroncons()) {
            for (PointConnexion p : t.getPointsConnexion()) {
                Troncon voisin = p.getTronconConnecte();
                if (voisin == null) {
                    continue;
                }
                boolean frontiere = (t.getCanton() == null || voisin.getCanton() == null)
                        ? (t instanceof Aiguillage || voisin instanceof Aiguillage)
                        : t.getCanton() != voisin.getCanton();
                if (frontiere) {
                    double nx = -Math.sin(p.getAngle());
                    double ny = Math.cos(p.getAngle());
                    g2.draw(new Line2D.Double(p.getX() - nx * 5, p.getY() - ny * 5, p.getX() + nx * 5, p.getY() + ny * 5));
                }
            }
        }
    }

    private void dessinerQuai(Graphics2D g2, Gare gare) {
        PointConnexion p0 = gare.getPointsConnexion().get(0);
        AffineTransform ancien = g2.getTransform();
        g2.translate(p0.getX(), p0.getY());
        g2.rotate(gare.getAngle());
        double l = gare.getLongueur();
        Rectangle2D quai = new Rectangle2D.Double(14, -16, l - 28, 7);
        g2.setColor(Theme.QUAI);
        g2.fill(quai);
        g2.setTransform(ancien);
    }

    private void dessinerAtelier(Graphics2D g2, Garage garage) {
        PointConnexion p0 = garage.getPointsConnexion().get(0);
        AffineTransform ancien = g2.getTransform();
        g2.translate(p0.getX(), p0.getY());
        g2.rotate(garage.getAngle());
        double l = garage.getLongueur();
        Rectangle2D hangar = new Rectangle2D.Double(14, -13, l - 28, 26);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(Theme.QUAI);
        g2.draw(hangar);
        Shape ancienClip = g2.getClip();
        g2.clip(hangar);
        g2.setColor(new Color(40, 43, 47));
        for (double x = -30; x < l + 30; x += 8) {
            g2.draw(new Line2D.Double(x, -14, x + 28, 14));
        }
        g2.setClip(ancienClip);
        g2.setTransform(ancien);
    }

    /** Un signal à chaque entrée reliée de l'aiguillage : mât et feu rouge ou vert. */
    private void dessinerSignaux(Graphics2D g2, Aiguillage a) {
        List<PointConnexion> pts = a.getPointsConnexion();
        Canton canton = a.getCanton();
        Train occupant = (canton == null) ? null : canton.getOccupant();
        for (PointConnexion p : pts) {
            if (p.getTronconConnecte() == null) {
                continue;
            }
            // Ouvert si l'aiguillage est libre, ou s'il est réservé par le train qui arrive de ce côté.
            boolean ouvert = occupant == null;
            if (occupant != null) {
                Troncon ou = occupant.getTronconActuel();
                boolean arriveDeCeCote = ou != null && ou.getCanton() != null
                        && ou.getCanton() == p.getTronconConnecte().getCanton();
                boolean brancheActive = pts.indexOf(p) == 0 || pts.indexOf(p) == a.getPositionActive() + 1;
                ouvert = arriveDeCeCote && brancheActive;
            }
            // Le signal se place à droite du sens de marche du train qui entre dans l'aiguillage.
            double sens = p.getAngle() + Math.PI;
            double dx = Math.cos(sens);
            double dy = Math.sin(sens);
            double nx = -dy;
            double ny = dx;
            double baseX = p.getX() - dx * 8 + nx * 7;
            double baseY = p.getY() - dy * 8 + ny * 7;
            dessinerSignal(g2, baseX, baseY, dx, dy, nx, ny, ouvert ? Theme.VERT : Theme.ROUGE);
        }
    }

    /** Symbole de signal : pied perpendiculaire, mât, feu tourné vers le train. */
    private void dessinerSignal(Graphics2D g2, double x, double y, double dx, double dy, double nx, double ny, Color feu) {
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(Theme.TEXTE_3);
        g2.draw(new Line2D.Double(x - dx * 3, y - dy * 3, x + dx * 3, y + dy * 3));
        g2.draw(new Line2D.Double(x, y, x - dx * 6, y - dy * 6));
        double cx = x - dx * 9.5;
        double cy = y - dy * 9.5;
        g2.setColor(feu);
        g2.fill(new Ellipse2D.Double(cx - 3.4, cy - 3.4, 6.8, 6.8));
    }

    private void dessinerPointsConnexion(Graphics2D g2) {
        g2.setStroke(new BasicStroke(1.2f));
        g2.setColor(Theme.ACCENT);
        for (Troncon t : reseau.getTroncons()) {
            for (PointConnexion p : t.getPointsConnexion()) {
                if (p.getTronconConnecte() == null) {
                    g2.draw(new Rectangle2D.Double(p.getX() - 4, p.getY() - 4, 8, 8));
                }
            }
        }
    }

    private void dessinerApercu(Graphics2D g2) {
        if (Double.isNaN(sourisX) || simulationEnCours()) {
            return;
        }
        Troncon apercu = controleurReseau.calculerApercu(sourisX, sourisY);
        if (apercu == null) {
            return;
        }
        PointConnexion proche = reseau.trouverPointProche(sourisX, sourisY, ControleurReseau.RAYON_AIMANT);
        if (proche != null && proche.getTronconConnecte() == null) {
            g2.setColor(Theme.ACCENT);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new Rectangle2D.Double(proche.getX() - 8, proche.getY() - 8, 16, 16));
        }
        g2.setColor(Theme.alpha(Theme.ACCENT, 0.75));
        g2.setStroke(STROKE_VOIE);
        g2.draw(formeTroncon(apercu));
    }

    /** Pointillé entre un train qui ralentit ou attend et le train qui le gêne. */
    private void dessinerLiensAnticipation(Graphics2D g2) {
        for (Train train : reseau.getTrains()) {
            Train gene = train.getTrainGenant();
            Train.Etat etat = train.getEtat();
            if (gene == null || (etat != Train.Etat.RALENTI && etat != Train.Etat.ATTENTE_SIGNAL)) {
                continue;
            }
            double[] a = train.getCoordonnees();
            double[] b = gene.getCoordonnees();
            g2.setColor(etat == Train.Etat.RALENTI ? Theme.AMBRE : Theme.ROUGE);
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] { 2f, 4f }, 0f));
            g2.draw(new Line2D.Double(a[0], a[1], b[0], b[1]));
        }
    }

    /** Le train : un trait plein de sa longueur, avec une pointe dans le sens de marche. */
    private void dessinerTrain(Graphics2D g2, Train train, long maintenant) {
        double[] pos = train.getCoordonnees();
        AffineTransform ancien = g2.getTransform();
        g2.translate(pos[0], pos[1]);
        g2.rotate(pos[2]);

        Path2D corps = new Path2D.Double();
        corps.moveTo(-20, -4);
        corps.lineTo(14, -4);
        corps.lineTo(20, 0);
        corps.lineTo(14, 4);
        corps.lineTo(-20, 4);
        corps.closePath();
        g2.setColor(Theme.FOND_PLAN);
        g2.setStroke(new BasicStroke(3f));
        g2.draw(corps);
        g2.setColor(Theme.couleurTrain(train));
        g2.fill(corps);

        if (train == trainSelectionne) {
            boolean visible = (maintenant / 450) % 2 == 0 || !simulationEnCours();
            if (visible) {
                g2.setColor(Theme.ACCENT);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new Rectangle2D.Double(-25, -9, 50, 18));
            }
        }
        g2.setTransform(ancien);
    }

    /** Case de numéro de train (« describer ») : identifiant, vitesse et état abrégé. */
    private void dessinerCaseTrain(Graphics2D g2, Train train) {
        double[] pos = train.getCoordonnees();
        Point2D e = versEcran(pos[0], pos[1]);
        Train.Etat etat = train.getEtat();
        double y = e.getY() - 22 * Math.max(0.7, echelle);
        String texte = String.format("%-4s%3.0f", train.getId(), train.getVitesseEffective());
        Color bord = (train == trainSelectionne) ? Theme.ACCENT : Theme.BORDURE;
        Theme.caseTexte(g2, texte, e.getX(), y, Theme.FOND_PLAN, bord, Theme.couleurTrain(train),
                Theme.policeMonoGras(11f));
        String detail = detailEtat(train, etat);
        if (detail != null) {
            g2.setFont(Theme.policeMono(10f));
            g2.setColor(Theme.couleurEtat(etat));
            g2.drawString(detail, (float) (e.getX() - g2.getFontMetrics().stringWidth(detail) / 2.0), (float) (y - 12));
        }
    }

    private String detailEtat(Train train, Train.Etat etat) {
        switch (etat) {
            case RALENTI: {
                Train gene = train.getTrainGenant();
                return "RAL" + (gene != null ? " " + gene.getId() : "");
            }
            case ATTENTE_SIGNAL: {
                Canton c = train.getCantonConvoite();
                return "ARR SIG" + (c != null ? " " + c.getId() : "");
            }
            case A_QUAI:
                return String.format("QUAI %.0fs", Math.max(0, train.getFinArret() - reseau.getHorloge().maintenant()));
            case EN_REPARATION:
                return String.format("ATELIER %.0fs", Math.max(0, train.getFinArret() - reseau.getHorloge().maintenant()));
            default:
                return train.estBesoinReparation() ? "> ATELIER" : null;
        }
    }

    private void dessinerEtiquettesGares(Graphics2D g2) {
        g2.setFont(Theme.policeMono(11f));
        for (Troncon t : reseau.getTroncons()) {
            if (!(t instanceof Gare) && !(t instanceof Garage)) {
                continue;
            }
            double ang = ((TronconDroit) t).getAngle();
            double l = t.getLongueur();
            String nom = (t instanceof Gare) ? ((Gare) t).getNom().toUpperCase() : "ATELIER";
            double ecart = (t instanceof Gare) ? 30 : 24;
            PointConnexion p0 = t.getPointsConnexion().get(0);
            double mx = p0.getX() + Math.cos(ang) * l / 2 + Math.sin(ang) * ecart;
            double my = p0.getY() + Math.sin(ang) * l / 2 - Math.cos(ang) * ecart;
            Point2D e = versEcran(mx, my);
            g2.setColor(Theme.TEXTE_2);
            g2.drawString(nom, (float) (e.getX() - g2.getFontMetrics().stringWidth(nom) / 2.0), (float) e.getY() + 4);
        }
    }

    private void dessinerEtiquettesAiguillages(Graphics2D g2) {
        g2.setFont(Theme.policeMono(10f));
        for (Troncon t : reseau.getTroncons()) {
            if (t instanceof Aiguillage) {
                Aiguillage a = (Aiguillage) t;
                PointConnexion p = t.getPointsConnexion().get(0);
                Point2D e = versEcran(p.getX(), p.getY());
                Canton c = a.getCanton();
                boolean enclenche = c != null && c.getOccupant() != null;
                g2.setColor(enclenche ? Theme.TEXTE : Theme.TEXTE_3);
                String texte = a.getId() + (a.getNbEntrees() > 1 ? "/" + (a.getPositionActive() + 1) : "");
                g2.drawString(texte, (float) e.getX() - 8, (float) (e.getY() + 22 * Math.max(0.7, echelle)));
            }
        }
    }

    private void dessinerLegende(Graphics2D g2) {
        int x = 12;
        int y = 12;
        int largeur = 196;
        int hauteur = 112;
        g2.setColor(Theme.FOND_PLAN);
        g2.fillRect(x, y, largeur, hauteur);
        g2.setColor(Theme.BORDURE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(x, y, largeur, hauteur);
        Font f = Theme.policeMono(10.5f);
        g2.setFont(f);
        g2.setColor(Theme.TEXTE_3);
        g2.drawString("LÉGENDE", x + 10, y + 16);

        int ly = y + 34;
        Stroke trait = new BasicStroke(4.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER);
        Color[] couleurs = { Theme.VOIE_LIBRE, Theme.ITINERAIRE, Theme.OCCUPEE };
        String[] textes = { "Voie libre", "Itinéraire tracé", "Zone occupée" };
        for (int i = 0; i < 3; i++) {
            g2.setStroke(trait);
            g2.setColor(couleurs[i]);
            g2.draw(new Line2D.Double(x + 10, ly - 4, x + 34, ly - 4));
            texteLegende(g2, textes[i], x + 44, ly, f);
            ly += 17;
        }
        dessinerSignal(g2, x + 9, ly - 4, -1, 0, 0, 1, Theme.VERT);
        dessinerSignal(g2, x + 23, ly - 4, -1, 0, 0, 1, Theme.ROUGE);
        texteLegende(g2, "Signal ouvert/fermé", x + 44, ly, f);
        ly += 17;
        g2.setColor(Theme.AMBRE);
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[] { 2f, 4f }, 0f));
        g2.draw(new Line2D.Double(x + 10, ly - 4, x + 34, ly - 4));
        texteLegende(g2, "Anticipation", x + 44, ly, f);
    }

    private void texteLegende(Graphics2D g2, String texte, int x, int y, Font f) {
        g2.setFont(f);
        g2.setColor(Theme.TEXTE_2);
        g2.drawString(texte, x, y);
    }

    /** Horloge de la simulation, façon afficheur de pupitre. */
    private void dessinerHorloge(Graphics2D g2) {
        boolean enCours = simulationEnCours();
        double t = reseau.getHorloge().maintenant();
        double facteur = reseau.getHorloge().getFacteur();
        String heure = String.format("%02d:%04.1f", (int) (t / 60), t % 60).replace(',', '.');
        String etat = enCours ? "SERVICE" : "ARRÊT";
        String vitesse = String.format("x%.2f", facteur).replace(',', '.');

        Font grand = Theme.policeMonoGras(15f);
        Font petit = Theme.policeMono(10.5f);
        g2.setFont(grand);
        int lHeure = g2.getFontMetrics().stringWidth(heure);
        g2.setFont(petit);
        int lEtat = Math.max(g2.getFontMetrics().stringWidth(etat), g2.getFontMetrics().stringWidth(vitesse));
        int largeur = lHeure + lEtat + 30;
        int hauteur = 38;
        int x = getWidth() - largeur - 12;
        int y = 12;
        g2.setColor(Theme.FOND_PLAN);
        g2.fillRect(x, y, largeur, hauteur);
        g2.setColor(Theme.BORDURE);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRect(x, y, largeur, hauteur);
        g2.setFont(grand);
        g2.setColor(Theme.ACCENT);
        g2.drawString(heure, x + 10, y + 25);
        g2.setFont(petit);
        g2.setColor(enCours ? Theme.VERT : Theme.TEXTE_3);
        g2.drawString(etat, x + lHeure + 20, y + 16);
        g2.setColor(Theme.TEXTE_3);
        g2.drawString(vitesse, x + lHeure + 20, y + 30);
    }

    /** Barre d'état en bas du plan : aide de l'outil courant à gauche, dernier message à droite. */
    private void dessinerBarreEtat(Graphics2D g2, long maintenant) {
        String texte;
        switch (controleurReseau.getOutilActif()) {
            case SELECTION:
                texte = "Clic : sélectionner un train / basculer un aiguillage   Glisser : déplacer   Molette : zoom   F : cadrer";
                break;
            case TRAIN:
                texte = "Clic sur une voie : poser un train (omnibus)   Molette : zoom";
                break;
            case SUPPRIMER:
                texte = "Clic : supprimer le tronçon visé   Molette : zoom";
                break;
            default:
                texte = "Clic : poser   Molette ou R : pivoter de 45°   Clic droit ou I : inverser   Maj+molette : zoom";
        }
        int h = 22;
        int y = getHeight() - h;
        g2.setColor(Theme.BANDEAU);
        g2.fillRect(0, y, getWidth(), h);
        g2.setColor(Theme.BORDURE);
        g2.drawLine(0, y, getWidth(), y);
        g2.setFont(Theme.police(11f));
        g2.setColor(Theme.TEXTE_3);
        g2.drawString(texte, 10, y + 15);
        if (message != null && maintenant <= finMessage) {
            g2.setFont(Theme.policeMono(11f));
            g2.setColor(Theme.ACCENT);
            int l = g2.getFontMetrics().stringWidth(message);
            g2.drawString(message, getWidth() - l - 10, y + 15);
        }
    }

    private void dessinerPlanVide(Graphics2D g2) {
        g2.setFont(Theme.policeMono(13f));
        g2.setColor(Theme.TEXTE_2);
        String l1 = "PLAN VIDE";
        g2.drawString(l1, getWidth() / 2f - g2.getFontMetrics().stringWidth(l1) / 2f, getHeight() / 2f - 10);
        g2.setFont(Theme.police(12f));
        g2.setColor(Theme.TEXTE_3);
        String l2 = "Choisissez un outil de voie, ou chargez le réseau de démonstration.";
        g2.drawString(l2, getWidth() / 2f - g2.getFontMetrics().stringWidth(l2) / 2f, getHeight() / 2f + 14);
    }
}
