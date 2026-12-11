package train.vue;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;
import train.controle.ModeOutil;

/**
 * Fabrique d'icônes vectorielles 16x16 pour les boutons de la barre d'outils.
 */
public final class IconesOutils {

    private IconesOutils() {
    }

    public static Icon pourOutil(ModeOutil outil) {
        return new IconeVectorielle(outil.name());
    }

    public static Icon pourAction(String cle) {
        return new IconeVectorielle(cle);
    }

    private static final class IconeVectorielle implements Icon {

        private final String type;

        private IconeVectorielle(String type) {
            this.type = type;
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(x, y);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (type) {
                case "SELECTION":
                    g2.setColor(new Color(30, 41, 59));
                    g2.fill(new Polygon(new int[] { 3, 3, 7, 10, 12, 9, 13 },
                            new int[] { 2, 13, 10, 14, 13, 9, 9 }, 7));
                    break;
                case "TRONCON_DROIT":
                    g2.setColor(new Color(51, 65, 85));
                    g2.drawLine(2, 13, 14, 3);
                    g2.setColor(new Color(148, 163, 184));
                    g2.drawLine(4, 9, 7, 12);
                    g2.drawLine(9, 4, 12, 7);
                    break;
                case "TRONCON_COURBE":
                    g2.setColor(new Color(51, 65, 85));
                    g2.draw(new Arc2D.Double(2, 3, 20, 20, 90, 90, Arc2D.OPEN));
                    break;
                case "AIGUILLAGE_2X1":
                    g2.setColor(new Color(15, 118, 110));
                    g2.drawLine(2, 8, 14, 8);
                    g2.drawLine(6, 8, 14, 3);
                    g2.fillOval(4, 6, 4, 4);
                    break;
                case "AIGUILLAGE_3X1":
                    g2.setColor(new Color(15, 118, 110));
                    g2.drawLine(2, 8, 14, 8);
                    g2.drawLine(6, 8, 14, 3);
                    g2.drawLine(6, 8, 14, 13);
                    g2.fillOval(4, 6, 4, 4);
                    break;
                case "AIGUILLAGE_4X1":
                    g2.setColor(new Color(15, 118, 110));
                    g2.drawLine(2, 8, 6, 8);
                    g2.drawLine(6, 8, 14, 2);
                    g2.drawLine(6, 8, 14, 6);
                    g2.drawLine(6, 8, 14, 10);
                    g2.drawLine(6, 8, 14, 14);
                    g2.fillOval(4, 6, 4, 4);
                    break;
                case "GARE":
                    g2.setColor(new Color(37, 99, 235));
                    g2.fill(new RoundRectangle2D.Double(2, 3, 12, 5, 2, 2));
                    g2.setColor(new Color(30, 41, 59));
                    g2.drawLine(2, 11, 14, 11);
                    break;
                case "GARAGE":
                    g2.setColor(new Color(100, 116, 139));
                    g2.drawRect(3, 4, 10, 8);
                    g2.setColor(new Color(30, 41, 59));
                    g2.drawLine(2, 12, 14, 12);
                    break;
                case "TRAIN":
                    g2.setColor(new Color(220, 38, 38));
                    g2.fill(new RoundRectangle2D.Double(2, 4, 12, 8, 3, 3));
                    g2.setColor(new Color(254, 240, 138));
                    g2.fillOval(10, 6, 3, 4);
                    break;
                case "SUPPRIMER":
                    g2.setColor(new Color(220, 38, 38));
                    g2.drawLine(4, 4, 12, 12);
                    g2.drawLine(12, 4, 4, 12);
                    break;
                case "PIVOTER":
                    g2.setColor(new Color(51, 65, 85));
                    g2.draw(new Arc2D.Double(3, 3, 10, 10, 45, 250, Arc2D.OPEN));
                    g2.fill(new Polygon(new int[] { 12, 14, 10 }, new int[] { 3, 7, 6 }, 3));
                    break;
                case "INVERSER":
                    g2.setColor(new Color(51, 65, 85));
                    g2.drawLine(3, 5, 13, 5);
                    g2.drawLine(10, 3, 13, 5);
                    g2.drawLine(3, 11, 13, 11);
                    g2.drawLine(3, 11, 6, 13);
                    break;
                case "DEMO":
                    g2.setColor(new Color(37, 99, 235));
                    g2.drawOval(2, 4, 12, 8);
                    break;
                case "EFFACER":
                    g2.setColor(new Color(100, 116, 139));
                    g2.drawRect(4, 4, 8, 10);
                    g2.drawLine(3, 4, 13, 4);
                    break;
                case "SAUVEGARDER":
                    g2.setColor(new Color(30, 41, 59));
                    g2.drawRect(3, 2, 10, 12);
                    g2.fillRect(5, 2, 6, 4);
                    break;
                case "CHARGER":
                    g2.setColor(new Color(217, 119, 6));
                    g2.drawRect(2, 5, 12, 8);
                    g2.drawLine(2, 5, 6, 3);
                    g2.drawLine(6, 3, 9, 5);
                    break;
                case "DEMARRER":
                    g2.setColor(new Color(22, 163, 74));
                    g2.fill(new Polygon(new int[] { 4, 13, 4 }, new int[] { 3, 8, 13 }, 3));
                    break;
                case "ARRETER":
                    g2.setColor(new Color(220, 38, 38));
                    g2.fillRect(4, 4, 8, 8);
                    break;
                default:
                    break;
            }
            g2.dispose();
        }
    }
}
