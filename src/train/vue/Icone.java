package train.vue;

import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.Icon;

/**
 * Petites icônes vectorielles dessinées dans la couleur du composant qui les porte.
 */
public class Icone implements Icon {

    public enum Type {
        SELECTION, DROIT, COURBE, AIGUILLAGE_2, AIGUILLAGE_3, AIGUILLAGE_4, GARE, GARAGE, TRAIN, SUPPRIMER,
        PIVOTER, INVERSER, LECTURE, PAUSE, REINITIALISER, OUVRIR, ENREGISTRER, AJUSTER, EFFACER, DEMO
    }

    private final Type type;
    private final int taille;

    public Icone(Type type) {
        this(type, 16);
    }

    public Icone(Type type, int taille) {
        this.type = type;
        this.taille = taille;
    }

    @Override
    public int getIconWidth() {
        return taille;
    }

    @Override
    public int getIconHeight() {
        return taille;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.lisser(g2);
        g2.translate(x, y);
        g2.scale(taille / 16.0, taille / 16.0);
        g2.setColor(c.getForeground());
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (type) {
            case SELECTION: {
                Path2D p = new Path2D.Double();
                p.moveTo(3, 2);
                p.lineTo(12, 9);
                p.lineTo(8, 9.5);
                p.lineTo(10.5, 14);
                p.lineTo(8.8, 14.8);
                p.lineTo(6.4, 10.4);
                p.lineTo(3, 13);
                p.closePath();
                g2.fill(p);
                break;
            }
            case DROIT:
                g2.draw(new Line2D.Double(2, 6, 14, 6));
                g2.draw(new Line2D.Double(2, 10, 14, 10));
                for (int i = 3; i <= 13; i += 3) {
                    g2.draw(new Line2D.Double(i, 4.5, i, 11.5));
                }
                break;
            case COURBE:
                g2.draw(new Arc2D.Double(-6, 3, 20, 20, 0, 90, Arc2D.OPEN));
                g2.draw(new Arc2D.Double(-2, 7, 12, 12, 0, 90, Arc2D.OPEN));
                break;
            case AIGUILLAGE_2:
                g2.draw(new Line2D.Double(2, 12, 14, 12));
                g2.draw(new Line2D.Double(5, 12, 14, 4));
                break;
            case AIGUILLAGE_3:
                g2.draw(new Line2D.Double(2, 8, 14, 8));
                g2.draw(new Line2D.Double(5, 8, 14, 2.5));
                g2.draw(new Line2D.Double(5, 8, 14, 13.5));
                break;
            case AIGUILLAGE_4:
                g2.draw(new Line2D.Double(2, 8, 14, 2));
                g2.draw(new Line2D.Double(2, 8, 14, 6));
                g2.draw(new Line2D.Double(2, 8, 14, 10));
                g2.draw(new Line2D.Double(2, 8, 14, 14));
                break;
            case GARE: {
                Path2D toit = new Path2D.Double();
                toit.moveTo(1.5, 7);
                toit.lineTo(8, 2.5);
                toit.lineTo(14.5, 7);
                g2.draw(toit);
                g2.draw(new Rectangle2D.Double(3.5, 7, 9, 6));
                g2.draw(new Line2D.Double(1.5, 14.5, 14.5, 14.5));
                break;
            }
            case GARAGE: {
                Path2D p = new Path2D.Double();
                p.moveTo(2, 14);
                p.lineTo(2, 6);
                p.lineTo(8, 2.5);
                p.lineTo(14, 6);
                p.lineTo(14, 14);
                g2.draw(p);
                g2.draw(new Line2D.Double(5, 9, 11, 9));
                g2.draw(new Line2D.Double(5, 11.5, 11, 11.5));
                g2.draw(new Line2D.Double(5, 14, 11, 14));
                break;
            }
            case TRAIN:
                g2.draw(new RoundRectangle2D.Double(3, 2, 10, 10, 3, 3));
                g2.draw(new Line2D.Double(3, 7, 13, 7));
                g2.fill(new Ellipse2D.Double(4.8, 8.6, 2, 2));
                g2.fill(new Ellipse2D.Double(9.2, 8.6, 2, 2));
                g2.draw(new Line2D.Double(5, 12, 3, 15));
                g2.draw(new Line2D.Double(11, 12, 13, 15));
                break;
            case SUPPRIMER:
                g2.draw(new Line2D.Double(3, 4.5, 13, 4.5));
                g2.draw(new Line2D.Double(6.5, 2.5, 9.5, 2.5));
                g2.draw(new RoundRectangle2D.Double(4.5, 4.5, 7, 9.5, 2, 2));
                g2.draw(new Line2D.Double(7, 7, 7, 11.5));
                g2.draw(new Line2D.Double(9, 7, 9, 11.5));
                break;
            case PIVOTER: {
                g2.draw(new Arc2D.Double(2.5, 2.5, 11, 11, 60, 270, Arc2D.OPEN));
                Path2D fleche = new Path2D.Double();
                fleche.moveTo(10, 1.5);
                fleche.lineTo(11.5, 4.6);
                fleche.lineTo(8.2, 5.2);
                g2.draw(fleche);
                break;
            }
            case INVERSER:
                g2.draw(new Line2D.Double(2, 5, 13, 5));
                g2.draw(new Line2D.Double(10, 2.5, 13, 5));
                g2.draw(new Line2D.Double(10, 7.5, 13, 5));
                g2.draw(new Line2D.Double(3, 11, 14, 11));
                g2.draw(new Line2D.Double(6, 8.5, 3, 11));
                g2.draw(new Line2D.Double(6, 13.5, 3, 11));
                break;
            case LECTURE: {
                Path2D p = new Path2D.Double();
                p.moveTo(4, 2.5);
                p.lineTo(13.5, 8);
                p.lineTo(4, 13.5);
                p.closePath();
                g2.fill(p);
                break;
            }
            case PAUSE:
                g2.fill(new RoundRectangle2D.Double(3.5, 2.5, 3.2, 11, 1.5, 1.5));
                g2.fill(new RoundRectangle2D.Double(9.3, 2.5, 3.2, 11, 1.5, 1.5));
                break;
            case REINITIALISER: {
                g2.draw(new Arc2D.Double(2.5, 2.5, 11, 11, 100, 290, Arc2D.OPEN));
                Path2D fleche = new Path2D.Double();
                fleche.moveTo(2.2, 2.2);
                fleche.lineTo(4.8, 5.2);
                fleche.lineTo(1.5, 6.3);
                g2.draw(fleche);
                break;
            }
            case OUVRIR: {
                Path2D p = new Path2D.Double();
                p.moveTo(1.5, 13.5);
                p.lineTo(1.5, 3);
                p.lineTo(6, 3);
                p.lineTo(7.5, 4.8);
                p.lineTo(13, 4.8);
                p.lineTo(13, 7);
                g2.draw(p);
                Path2D q = new Path2D.Double();
                q.moveTo(1.5, 13.5);
                q.lineTo(4, 7);
                q.lineTo(15, 7);
                q.lineTo(12.5, 13.5);
                q.closePath();
                g2.draw(q);
                break;
            }
            case ENREGISTRER:
                g2.draw(new RoundRectangle2D.Double(2, 2, 12, 12, 2, 2));
                g2.draw(new Rectangle2D.Double(5, 2, 6, 4));
                g2.draw(new Rectangle2D.Double(4.5, 9, 7, 5));
                break;
            case AJUSTER:
                g2.draw(new Line2D.Double(2, 6, 2, 2));
                g2.draw(new Line2D.Double(2, 2, 6, 2));
                g2.draw(new Line2D.Double(10, 2, 14, 2));
                g2.draw(new Line2D.Double(14, 2, 14, 6));
                g2.draw(new Line2D.Double(14, 10, 14, 14));
                g2.draw(new Line2D.Double(14, 14, 10, 14));
                g2.draw(new Line2D.Double(6, 14, 2, 14));
                g2.draw(new Line2D.Double(2, 14, 2, 10));
                g2.draw(new Rectangle2D.Double(5.5, 5.5, 5, 5));
                break;
            case EFFACER:
                g2.draw(new Line2D.Double(3.5, 3.5, 12.5, 12.5));
                g2.draw(new Line2D.Double(12.5, 3.5, 3.5, 12.5));
                break;
            case DEMO: {
                Path2D p = new Path2D.Double();
                p.moveTo(8, 1.5);
                p.lineTo(9.8, 6.2);
                p.lineTo(14.5, 6.4);
                p.lineTo(10.8, 9.4);
                p.lineTo(12.1, 14.2);
                p.lineTo(8, 11.4);
                p.lineTo(3.9, 14.2);
                p.lineTo(5.2, 9.4);
                p.lineTo(1.5, 6.4);
                p.lineTo(6.2, 6.2);
                p.closePath();
                g2.draw(p);
                break;
            }
            default:
                break;
        }
        g2.dispose();
    }
}
