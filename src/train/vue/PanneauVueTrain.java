package train.vue;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import javax.swing.JPanel;
import train.modele.Canton;
import train.modele.Garage;
import train.modele.Gare;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;

/**
 * Vue de train (caméra embarquée en cabine de conduite) suivant le train sélectionné.
 */
public class PanneauVueTrain extends JPanel {

    private final Reseau reseau;
    private Train trainSuivi;

    public PanneauVueTrain(Reseau reseau) {
        this.reseau = reseau;
        setBackground(Color.BLACK);
    }

    public void setTrainSuivi(Train train) {
        this.trainSuivi = train;
        rafraichir();
    }

    public void rafraichir() {
        repaint();
    }

    private Train resoudreTrain() {
        List<Train> trains = reseau.getTrains();
        if (trains.isEmpty()) {
            return null;
        }
        if (trainSuivi != null && trains.contains(trainSuivi)) {
            return trainSuivi;
        }
        trainSuivi = trains.get(0);
        return trainSuivi;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int horizonY = (int) (h * 0.42);
        int cabineY = (int) (h * 0.72);
        int cx = w / 2;

        Train train = resoudreTrain();
        if (train == null) {
            g2.setColor(new Color(30, 41, 59));
            g2.fillRect(0, 0, w, h);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 15));
            g2.drawString("Aucun train à bord — ajoutez un train sur le réseau.", 40, h / 2);
            return;
        }

        // Ciel et terrain
        g2.setPaint(new GradientPaint(0, 0, new Color(56, 189, 248), 0, horizonY, new Color(224, 242, 254)));
        g2.fillRect(0, 0, w, horizonY);
        g2.setPaint(new GradientPaint(0, horizonY, new Color(134, 239, 172), 0, cabineY, new Color(74, 222, 128)));
        g2.fillRect(0, horizonY, w, cabineY - horizonY);

        // Ballast en perspective
        int basDemiLargeur = Math.max(160, w / 3);
        Polygon ballast = new Polygon(
                new int[] { cx - 18, cx + 18, cx + basDemiLargeur, cx - basDemiLargeur },
                new int[] { horizonY, horizonY, cabineY, cabineY }, 4);
        g2.setColor(new Color(148, 163, 184));
        g2.fill(ballast);

        // Traverses animées selon l'avancement du train
        double phase = (train.getAvancement() % 40.0) / 40.0;
        g2.setColor(new Color(71, 85, 105));
        for (int i = 0; i < 12; i++) {
            double t = (i + phase) / 12.0;
            double p = t * t; // perspective quadratique
            int y = horizonY + (int) (p * (cabineY - horizonY));
            int demiW = 14 + (int) (p * (basDemiLargeur - 30));
            g2.setStroke(new BasicStroke((float) (1.0 + p * 5.0)));
            g2.drawLine(cx - demiW, y, cx + demiW, y);
        }

        // Deux rails convergents vers l'horizon
        g2.setColor(new Color(30, 41, 59));
        g2.setStroke(new BasicStroke(4.0f));
        g2.drawLine(cx - 8, horizonY, cx - basDemiLargeur + 50, cabineY);
        g2.drawLine(cx + 8, horizonY, cx + basDemiLargeur - 50, cabineY);

        // Signalisation en bord de voie
        dessinerSignalVoie(g2, train, cx + basDemiLargeur - 10, horizonY + 30);

        // Bandeau gare / garage
        Troncon courant = train.getTronconActuel();
        if (courant instanceof Gare) {
            dessinerBandeauLieu(g2, "GARE : " + ((Gare) courant).getNom(), new Color(37, 99, 235), cx, 54);
        } else if (courant instanceof Garage) {
            dessinerBandeauLieu(g2, "GARAGE DE RÉPARATION", new Color(100, 116, 139), cx, 54);
        }

        // Tableau de bord de la cabine (bas)
        dessinerCabine(g2, train, w, h, cabineY);
    }

    private void dessinerSignalVoie(Graphics2D g2, Train train, int x, int y) {
        g2.setColor(new Color(30, 41, 59));
        g2.fillRect(x - 3, y, 6, 95);
        g2.fill(new RoundRectangle2D.Double(x - 16, y - 48, 32, 52, 8, 8));

        Color feu = train.estEnAttenteCanton()
                ? new Color(239, 68, 68)
                : (train.estEnRalentissementAnticipe() ? new Color(245, 158, 11) : new Color(34, 197, 94));
        g2.setColor(feu);
        g2.fillOval(x - 10, y - 34, 20, 20);
    }

    private void dessinerBandeauLieu(Graphics2D g2, String texte, Color couleur, int cx, int y) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 14));
        int tw = g2.getFontMetrics().stringWidth(texte) + 28;
        g2.setColor(couleur);
        g2.fill(new RoundRectangle2D.Double(cx - tw / 2, y, tw, 30, 10, 10));
        g2.setColor(Color.WHITE);
        g2.drawString(texte, cx - tw / 2 + 14, y + 20);
    }

    private void dessinerCabine(Graphics2D g2, Train train, int w, int h, int cabineY) {
        g2.setColor(new Color(15, 23, 42));
        g2.fillRect(0, cabineY, w, h - cabineY);
        g2.setColor(new Color(51, 65, 85));
        g2.setStroke(new BasicStroke(3.0f));
        g2.drawLine(0, cabineY, w, cabineY);

        // Compteur de vitesse à gauche
        int jx = 70;
        int jy = cabineY + 20;
        int jr = 84;
        g2.setColor(new Color(30, 41, 59));
        g2.fillOval(jx, jy, jr, jr);
        g2.setColor(new Color(148, 163, 184));
        g2.setStroke(new BasicStroke(2.0f));
        g2.draw(new Arc2D.Double(jx + 6, jy + 6, jr - 12, jr - 12, 225, -270, Arc2D.OPEN));

        double ratioV = Math.min(1.0, train.getVitesseEffective() / 220.0);
        double ang = Math.toRadians(225 - ratioV * 270);
        int cxJ = jx + jr / 2;
        int cyJ = jy + jr / 2;
        g2.setColor(new Color(239, 68, 68));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawLine(cxJ, cyJ, cxJ + (int) (Math.cos(ang) * 30), cyJ - (int) (Math.sin(ang) * 30));

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.drawString(String.format("%.0f px/s", train.getVitesseEffective()), jx + 12, jy + jr + 18);

        // Informations de conduite à droite du compteur
        int ix = 190;
        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        g2.drawString("Cabine : " + train.getId(), ix, cabineY + 34);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        Troncon t = train.getTronconActuel();
        Canton c = (t != null) ? t.getCanton() : null;
        g2.setColor(new Color(203, 213, 225));
        g2.drawString("Tronçon : " + (t != null ? t.getId() : "-")
                + "   |   Canton : " + (c != null ? c.getId() : "Croisement")
                + String.format("   |   Fin tronçon : %.0f px", train.getDistanceRestanteTroncon()),
                ix, cabineY + 60);

        String msgEtat = train.estEnAttenteCanton()
                ? "ARRÊT : Canton en aval occupé"
                : (train.estEnRalentissementAnticipe()
                        ? "RALENTISSEMENT ANTICIPÉ : Conflit détecté en aval"
                        : "VOIE LIBRE : Vitesse nominale (" + Math.round(train.getVitesse()) + " px/s)");
        Color colEtat = train.estEnAttenteCanton()
                ? new Color(248, 113, 113)
                : (train.estEnRalentissementAnticipe() ? new Color(251, 191, 36) : new Color(74, 222, 128));
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(colEtat);
        g2.drawString(msgEtat, ix, cabineY + 86);
    }
}
