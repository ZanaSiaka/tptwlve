package train.vue;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import train.modele.Train;

/**
 * Couleurs, polices et petites aides de dessin partagées par toute l'interface (inspiré des TCO des postes d'aiguillage).
 */
public final class Theme {

    private Theme() {
    }

    // Pupitre (fenêtre, barres, panneau latéral) : gris industriel neutre
    public static final Color FOND = new Color(34, 36, 39);
    public static final Color CARTE = new Color(43, 46, 50);
    public static final Color CARTE_SURVOL = new Color(56, 60, 65);
    public static final Color BORDURE = new Color(70, 74, 80);
    public static final Color BANDEAU = new Color(26, 28, 30);
    public static final Color TEXTE = new Color(216, 218, 220);
    public static final Color TEXTE_2 = new Color(162, 166, 170);
    public static final Color TEXTE_3 = new Color(114, 118, 124);
    /** Couleur de sélection (jaune de pupitre). */
    public static final Color ACCENT = new Color(240, 196, 52);

    // États
    public static final Color VERT = new Color(46, 196, 92);
    public static final Color ROUGE = new Color(226, 44, 44);
    public static final Color AMBRE = new Color(238, 158, 32);
    public static final Color BLEU = new Color(84, 160, 226);
    public static final Color VIOLET = new Color(168, 132, 226);

    // TCO (tableau de contrôle optique) : fond noir, voie grise, itinéraire blanc, zone occupée rouge
    public static final Color FOND_PLAN = new Color(5, 6, 7);
    public static final Color VOIE_LIBRE = new Color(116, 120, 126);
    public static final Color VOIE_INACTIVE = new Color(48, 51, 55);
    public static final Color ITINERAIRE = new Color(238, 238, 232);
    public static final Color OCCUPEE = ROUGE;
    public static final Color QUAI = new Color(92, 96, 102);

    private static final List<Color> PALETTE_TRAINS = Arrays.asList(
            new Color(246, 208, 64),
            new Color(84, 206, 226),
            new Color(130, 216, 104),
            new Color(232, 120, 196),
            new Color(246, 150, 64),
            new Color(226, 226, 226),
            new Color(172, 150, 236));

    private static final Map<String, Color> COULEURS_TRAINS = new HashMap<>();

    private static final String FAMILLE = choisirFamille();

    private static final String FAMILLE_MONO = choisirParmi(Font.MONOSPACED,
            "Menlo", "Consolas", "DejaVu Sans Mono", "Liberation Mono");

    private static String choisirFamille() {
        return choisirParmi(Font.SANS_SERIF, "Helvetica", "Arial", "DejaVu Sans");
    }

    private static String choisirParmi(String defaut, String... candidates) {
        List<String> disponibles = Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String f : candidates) {
            if (disponibles.contains(f)) {
                return f;
            }
        }
        return defaut;
    }

    public static Font police(float taille) {
        return new Font(FAMILLE, Font.PLAIN, 12).deriveFont(taille);
    }

    public static Font policeGras(float taille) {
        return new Font(FAMILLE, Font.BOLD, 12).deriveFont(taille);
    }

    public static Font policeMono(float taille) {
        return new Font(FAMILLE_MONO, Font.PLAIN, 12).deriveFont(taille);
    }

    public static Font policeMonoGras(float taille) {
        return new Font(FAMILLE_MONO, Font.BOLD, 12).deriveFont(taille);
    }

    /** Couleur stable d'un train (attribuée à la première rencontre de son identifiant). */
    public static synchronized Color couleurTrain(Train train) {
        return COULEURS_TRAINS.computeIfAbsent(train.getId(),
                id -> PALETTE_TRAINS.get(COULEURS_TRAINS.size() % PALETTE_TRAINS.size()));
    }

    public static Color couleurEtat(Train.Etat etat) {
        switch (etat) {
            case EN_MARCHE:
                return VERT;
            case RALENTI:
                return AMBRE;
            case ATTENTE_SIGNAL:
                return ROUGE;
            case A_QUAI:
                return BLEU;
            case EN_REPARATION:
                return VIOLET;
            default:
                return TEXTE_3;
        }
    }

    public static Color alpha(Color c, double a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) Math.max(0, Math.min(255, a * 255)));
    }

    public static Color melanger(Color a, Color b, double t) {
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static void lisser(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /**
     * Dessine une case rectangulaire centrée sur (cx, cy), à la manière d'une case de numéro de train
     * sur un TCO, et retourne sa largeur.
     */
    public static double caseTexte(Graphics2D g2, String texte, double cx, double cy,
                                   Color fond, Color bord, Color couleurTexte, Font police) {
        g2.setFont(police);
        FontMetrics fm = g2.getFontMetrics();
        double largeur = fm.stringWidth(texte) + 8;
        double hauteur = fm.getAscent() + 5;
        Rectangle2D forme = new Rectangle2D.Double(Math.round(cx - largeur / 2) + 0.5, Math.round(cy - hauteur / 2) + 0.5,
                Math.round(largeur), Math.round(hauteur));
        g2.setColor(fond);
        g2.fill(forme);
        if (bord != null) {
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(bord);
            g2.draw(forme);
        }
        g2.setColor(couleurTexte);
        g2.drawString(texte, (float) (cx - fm.stringWidth(texte) / 2.0),
                (float) (cy + (fm.getAscent() - fm.getDescent()) / 2.0 + 0.5));
        return largeur;
    }
}
