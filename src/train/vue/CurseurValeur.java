package train.vue;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import javax.swing.JComponent;

/**
 * Curseur horizontal dessiné à la main, avec sa valeur affichée à droite.
 */
public class CurseurValeur extends JComponent {

    private final double min;
    private final double max;
    private double valeur;
    private final DoubleFunction<String> format;
    private DoubleConsumer onChange;

    public CurseurValeur(double min, double max, double valeur, DoubleFunction<String> format) {
        this.min = min;
        this.max = max;
        this.valeur = valeur;
        this.format = format;
        setPreferredSize(new Dimension(220, 26));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                placer(e.getX());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                placer(e.getX());
            }
        };
        addMouseListener(souris);
        addMouseMotionListener(souris);
    }

    public void setOnChange(DoubleConsumer onChange) {
        this.onChange = onChange;
    }

    public double getValeur() {
        return valeur;
    }

    /** Change la valeur sans prévenir l'écouteur. */
    public void setValeur(double v) {
        this.valeur = Math.max(min, Math.min(max, v));
        repaint();
    }

    private double largeurPiste() {
        return getWidth() - 62;
    }

    private void placer(int x) {
        if (!isEnabled()) {
            return;
        }
        double t = Math.max(0, Math.min(1, (x - 8) / largeurPiste()));
        valeur = min + t * (max - min);
        repaint();
        if (onChange != null) {
            onChange.accept(valeur);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        double piste = largeurPiste();
        int cy = getHeight() / 2;
        double t = (valeur - min) / (max - min);
        g2.setColor(Theme.FOND_PLAN);
        g2.fillRect(8, cy - 2, (int) piste, 4);
        g2.setColor(Theme.BORDURE);
        g2.drawRect(8, cy - 2, (int) piste, 4);
        g2.setColor(isEnabled() ? Theme.TEXTE_2 : Theme.TEXTE_3);
        g2.fillRect(9, cy - 1, (int) (piste * t), 3);
        int kx = (int) Math.round(8 + piste * t);
        g2.setColor(isEnabled() ? Theme.CARTE_SURVOL : Theme.CARTE);
        g2.fillRect(kx - 4, cy - 8, 8, 16);
        g2.setColor(isEnabled() ? Theme.TEXTE_2 : Theme.BORDURE);
        g2.drawRect(kx - 4, cy - 8, 8, 16);
        g2.drawLine(kx, cy - 4, kx, cy + 4);
        Theme.lisser(g2);
        g2.setFont(Theme.policeMono(11.5f));
        g2.setColor(isEnabled() ? Theme.ACCENT : Theme.TEXTE_3);
        String texte = format.apply(valeur);
        g2.drawString(texte, getWidth() - g2.getFontMetrics().stringWidth(texte) - 2,
                (float) (cy + g2.getFontMetrics().getAscent() / 2.0 - 2));
        g2.dispose();
    }
}
