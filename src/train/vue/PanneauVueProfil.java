package train.vue;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.JPanel;
import train.modele.Aiguillage;
import train.modele.Canton;
import train.modele.Garage;
import train.modele.Gare;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;

/**
 * Vue de profil (coupe latérale) affichant les tronçons, gares, garages,
 * signaux de cantons et locomotives vues de côté.
 */
public class PanneauVueProfil extends JPanel {

    private final Reseau reseau;

    public PanneauVueProfil(Reseau reseau) {
        this.reseau = reseau;
        setBackground(Color.WHITE);
    }

    public void rafraichir() {
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int solY = (int) (h * 0.68);

        // Ciel et sol
        g2.setPaint(new GradientPaint(0, 0, new Color(224, 242, 254), 0, solY, new Color(248, 250, 252)));
        g2.fillRect(0, 0, w, solY);
        g2.setColor(new Color(226, 232, 240));
        g2.fillRect(0, solY, w, h - solY);

        // Titre
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(new Color(30, 41, 59));
        g2.drawString("Vue de profil — Coupe longitudinale du réseau", 18, 26);

        List<Troncon> troncons = reseau.getTroncons();
        if (troncons.isEmpty()) {
            g2.setColor(new Color(100, 116, 139));
            g2.drawString("Aucun tronçon sur le réseau.", 18, 52);
            return;
        }

        int marge = 40;
        int largeurUtile = Math.max(200, w - 2 * marge);
        double longueurTotale = 0.0;
        for (Troncon t : troncons) {
            longueurTotale += Math.max(1.0, t.getLongueur());
        }

        // Ballast et rail continu
        g2.setColor(new Color(148, 163, 184));
        g2.fillRect(marge, solY - 6, largeurUtile, 8);
        g2.setColor(new Color(51, 65, 85));
        g2.setStroke(new BasicStroke(3.0f));
        g2.drawLine(marge, solY - 7, marge + largeurUtile, solY - 7);

        // Dessin des segments de tronçons, gares, garages et signaux
        double xCourant = marge;
        for (Troncon t : troncons) {
            double segW = (Math.max(1.0, t.getLongueur()) / longueurTotale) * largeurUtile;
            int sx = (int) Math.round(xCourant);
            int sw = Math.max(4, (int) Math.round(segW));

            // Séparateur d'emboîtement
            g2.setColor(new Color(100, 116, 139));
            g2.setStroke(new BasicStroke(1.0f));
            g2.drawLine(sx, solY - 12, sx, solY + 8);

            // Bandeau de canton en bas
            Canton canton = t.getCanton();
            if (canton != null) {
                g2.setColor(canton.estLibre() ? new Color(34, 197, 94, 130) : new Color(234, 88, 12, 180));
                g2.fillRect(sx, solY + 12, sw, 8);
            }

            // Éléments en élévation
            if (t instanceof Gare) {
                dessinerGareProfil(g2, (Gare) t, sx, sw, solY);
            } else if (t instanceof Garage) {
                dessinerGarageProfil(g2, sx, sw, solY);
            } else if (t instanceof Aiguillage) {
                dessinerSignalAiguillage(g2, (Aiguillage) t, sx, solY);
            }

            // Trains présents sur ce tronçon
            for (Train train : reseau.getTrains()) {
                if (train.getTronconActuel() == t) {
                    double ratio = Math.max(0.0, Math.min(1.0, train.getAvancement() / Math.max(1.0, t.getLongueur())));
                    int tx = sx + (int) (ratio * sw);
                    dessinerTrainProfil(g2, train, tx, solY - 8);
                }
            }

            xCourant += segW;
        }

        // Légende en bas
        g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
        g2.setColor(new Color(71, 85, 105));
        g2.drawString("Vert : canton libre  |  Orange : canton occupé  |  Signaux bleus/verts : aiguillages Auto/Manuel",
                marge, h - 18);
    }

    private void dessinerGareProfil(Graphics2D g2, Gare gare, int x, int w, int solY) {
        int quaiW = Math.max(24, w - 4);
        g2.setColor(new Color(37, 99, 235));
        g2.fillRect(x + 2, solY - 46, quaiW, 6);
        g2.setColor(new Color(59, 130, 246, 180));
        g2.fillRect(x + 6, solY - 40, 4, 32);
        if (quaiW > 20) {
            g2.fillRect(x + quaiW - 8, solY - 40, 4, 32);
        }
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.setColor(new Color(30, 64, 175));
        g2.drawString(gare.getNom(), x + 2, solY - 52);
    }

    private void dessinerGarageProfil(Graphics2D g2, int x, int w, int solY) {
        int gw = Math.max(20, w - 2);
        g2.setColor(new Color(100, 116, 139, 90));
        g2.fillRect(x + 1, solY - 38, gw, 30);
        g2.setColor(new Color(71, 85, 105));
        g2.drawRect(x + 1, solY - 38, gw, 30);
        g2.setFont(new Font("SansSerif", Font.BOLD, 10));
        g2.drawString("Garage", x + 3, solY - 43);
    }

    private void dessinerSignalAiguillage(Graphics2D g2, Aiguillage a, int x, int solY) {
        g2.setColor(new Color(51, 65, 85));
        g2.fillRect(x - 1, solY - 56, 3, 48);
        g2.setColor(a.estModeAutomatique() ? new Color(37, 99, 235) : new Color(15, 118, 110));
        g2.fillOval(x - 6, solY - 64, 12, 12);
        g2.setFont(new Font("SansSerif", Font.BOLD, 9));
        g2.drawString(a.getId(), x - 7, solY - 68);
    }

    private void dessinerTrainProfil(Graphics2D g2, Train train, int x, int railY) {
        boolean attente = train.estEnAttenteCanton();
        boolean ralenti = train.estEnRalentissementAnticipe();

        if (ralenti && !attente) {
            g2.setColor(new Color(245, 158, 11, 90));
            Polygon faisceau = new Polygon(
                    new int[] { x + 26, x + 76, x + 76 },
                    new int[] { railY - 12, railY - 26, railY + 2 }, 3);
            g2.fill(faisceau);
        }

        // Châssis et carrosserie
        Color corps = attente ? new Color(234, 88, 12)
                : (ralenti ? new Color(217, 119, 6) : new Color(220, 38, 38));
        g2.setColor(corps);
        g2.fill(new RoundRectangle2D.Double(x - 26, railY - 24, 52, 18, 8, 8));

        // Pare-brise cabine
        g2.setColor(new Color(186, 230, 253));
        g2.fill(new RoundRectangle2D.Double(x + 12, railY - 21, 10, 7, 3, 3));

        // Phare avant
        g2.setColor(new Color(254, 240, 138));
        g2.fill(new Ellipse2D.Double(x + 22, railY - 12, 4, 4));

        // Roues sur le rail
        g2.setColor(new Color(30, 41, 59));
        g2.fillOval(x - 20, railY - 7, 8, 8);
        g2.fillOval(x - 4, railY - 7, 8, 8);
        g2.fillOval(x + 12, railY - 7, 8, 8);

        // Étiquette
        g2.setFont(new Font("SansSerif", Font.BOLD, 11));
        g2.setColor(new Color(15, 23, 42));
        String etat = attente ? " [attente]" : (ralenti ? " [ralenti]" : "");
        g2.drawString(train.getId() + etat + String.format(" (%.0f px/s)", train.getVitesseEffective()),
                x - 26, railY - 30);
    }
}
