package train.vue;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.AbstractButton;
import javax.swing.ButtonModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;

/**
 * Boutons plats à angles droits, identiques sur tous les systèmes.
 */
public final class BoutonPlat {

    private BoutonPlat() {
    }

    /** Bouton d'action. {@code couleur} null = bouton discret. */
    public static JButton creer(String texte, Icon icone, Color couleur) {
        JButton b = new JButton(texte, icone) {
            @Override
            protected void paintComponent(Graphics g) {
                peindreFond(this, g, couleur, false);
                super.paintComponent(g);
            }
        };
        configurer(b, couleur);
        return b;
    }

    /** Bouton bascule d'outil (sélectionné = surligné). */
    public static JToggleButton creerOutil(String texte, Icon icone) {
        JToggleButton b = new JToggleButton(texte, icone) {
            @Override
            protected void paintComponent(Graphics g) {
                setForeground(isSelected() ? Theme.ACCENT : Theme.TEXTE);
                peindreFond(this, g, null, isSelected());
                super.paintComponent(g);
            }
        };
        configurer(b, null);
        return b;
    }

    private static void configurer(AbstractButton b, Color couleur) {
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setFocusable(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setForeground(couleur != null ? couleur : Theme.TEXTE);
        b.setFont(Theme.police(12f));
        b.setIconTextGap(6);
        b.setBorder(new EmptyBorder(5, 9, 5, 10));
    }

    /**
     * Fond plat à angles droits, à la manière d'un bouton de pupitre. Un bouton coloré garde un fond neutre :
     * seule sa couleur de texte et un liseré à gauche le distinguent.
     */
    private static void peindreFond(AbstractButton b, Graphics g, Color couleur, boolean selectionne) {
        Graphics2D g2 = (Graphics2D) g.create();
        ButtonModel m = b.getModel();
        int w = b.getWidth();
        int h = b.getHeight();
        Color fond;
        if (!b.isEnabled()) {
            fond = Theme.FOND;
            b.setForeground(Theme.TEXTE_3);
        } else if (selectionne) {
            fond = Theme.BANDEAU;
        } else {
            fond = m.isPressed() ? Theme.BANDEAU : (m.isRollover() ? Theme.CARTE_SURVOL : Theme.CARTE);
            b.setForeground(couleur != null ? couleur : Theme.TEXTE);
        }
        g2.setColor(fond);
        g2.fillRect(0, 0, w, h);
        g2.setColor(Theme.BORDURE);
        g2.drawRect(0, 0, w - 1, h - 1);
        if (selectionne) {
            g2.setColor(Theme.ACCENT);
            g2.fillRect(1, h - 3, w - 2, 2);
        } else if (couleur != null && b.isEnabled()) {
            g2.setColor(couleur);
            g2.fillRect(1, 1, 3, h - 2);
        }
        g2.dispose();
    }
}
