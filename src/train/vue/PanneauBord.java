package train.vue;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import train.controle.ControleurReseau;
import train.controle.ControleurSimulation;
import train.modele.Aiguillage;
import train.modele.Canton;
import train.modele.PlanHoraire;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;

/**
 * Tableau de bord latéral : simulation, trains (état, vitesse, horaire, usure), aiguillages,
 * cantons et journal des événements, mis à jour en direct.
 */
public class PanneauBord extends JPanel {

    private static final int LARGEUR = 340;

    private final Reseau reseau;
    private final ControleurSimulation controleurSimulation;
    private final ControleurReseau controleurReseau;
    private final PanneauReseau panneauReseau;

    private final JLabel lblResume;
    private final CurseurValeur curseurTemps;
    private final JPanel listeTrains;
    private final JLabel lblTrainSelectionne;
    private final CurseurValeur curseurVitesse;
    private final JButton btnGarage;
    private final JButton btnRetirer;
    private final JPanel zoneAiguillages;
    private final GrilleCantons grilleCantons;
    private final VueJournal vueJournal;

    private Train trainCourant;
    private List<Train> trainsAffiches = new ArrayList<>();
    private List<Aiguillage> aiguillagesAffiches = new ArrayList<>();

    public PanneauBord(Reseau reseau, ControleurSimulation controleurSimulation,
                       ControleurReseau controleurReseau, PanneauReseau panneauReseau) {
        this.reseau = reseau;
        this.controleurSimulation = controleurSimulation;
        this.controleurReseau = controleurReseau;
        this.panneauReseau = panneauReseau;

        setPreferredSize(new Dimension(LARGEUR, 0));
        setBackground(Theme.FOND);
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.BORDURE));
        setLayout(new BorderLayout());

        JPanel contenu = new JPanel();
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBackground(Theme.FOND);
        contenu.setBorder(new EmptyBorder(0, 0, 8, 0));

        // Simulation
        Carte carteSimulation = new Carte("SIMULATION");
        lblResume = etiquette("", Theme.TEXTE_2, 11.5f);
        lblResume.setFont(Theme.policeMono(11f));
        carteSimulation.ajouter(lblResume);
        carteSimulation.ajouter(Box.createVerticalStrut(8));
        carteSimulation.ajouter(etiquette("Vitesse du temps", Theme.TEXTE_3, 11f));
        curseurTemps = new CurseurValeur(0.25, 4.0, 1.0, v -> String.format("×%.2f", v));
        curseurTemps.setOnChange(controleurSimulation::setFacteurTemps);
        carteSimulation.ajouter(curseurTemps);
        ajouterCarte(contenu, carteSimulation);

        // Trains
        Carte carteTrains = new Carte("TRAINS");
        listeTrains = new JPanel();
        listeTrains.setOpaque(false);
        listeTrains.setLayout(new BoxLayout(listeTrains, BoxLayout.Y_AXIS));
        listeTrains.setAlignmentX(Component.LEFT_ALIGNMENT);
        carteTrains.ajouter(listeTrains);
        ajouterCarte(contenu, carteTrains);

        // Train sélectionné
        Carte carteControle = new Carte("TRAIN SÉLECTIONNÉ");
        lblTrainSelectionne = etiquette("Aucun train", Theme.TEXTE, 12.5f);
        lblTrainSelectionne.setFont(Theme.policeMonoGras(12f));
        carteControle.ajouter(lblTrainSelectionne);
        carteControle.ajouter(Box.createVerticalStrut(6));
        carteControle.ajouter(etiquette("Vitesse nominale (px/s)", Theme.TEXTE_3, 11f));
        curseurVitesse = new CurseurValeur(20, 220, 90, v -> String.format("%.0f", v));
        curseurVitesse.setOnChange(v -> {
            if (trainCourant != null) {
                trainCourant.setVitesse(v);
            }
        });
        carteControle.ajouter(curseurVitesse);
        carteControle.ajouter(Box.createVerticalStrut(6));
        JPanel actions = new JPanel(new GridLayout(1, 2, 6, 0));
        actions.setOpaque(false);
        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        btnGarage = BoutonPlat.creer("Au garage", null, null);
        btnGarage.addActionListener(e -> {
            if (trainCourant != null) {
                trainCourant.envoyerAuGarage();
            }
        });
        btnRetirer = BoutonPlat.creer("Retirer", null, null);
        btnRetirer.addActionListener(e -> {
            if (trainCourant != null) {
                controleurSimulation.retirerTrain(trainCourant);
                trainCourant = null;
                panneauReseau.setTrainSelectionne(null);
                rafraichir();
            }
        });
        actions.add(btnGarage);
        actions.add(btnRetirer);
        carteControle.ajouter(actions);
        ajouterCarte(contenu, carteControle);

        // Aiguillages
        Carte carteAiguillages = new Carte("AIGUILLAGES");
        zoneAiguillages = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        zoneAiguillages.setOpaque(false);
        zoneAiguillages.setAlignmentX(Component.LEFT_ALIGNMENT);
        carteAiguillages.ajouter(zoneAiguillages);
        ajouterCarte(contenu, carteAiguillages);

        // Cantons
        Carte carteCantons = new Carte("CANTONS");
        grilleCantons = new GrilleCantons();
        carteCantons.ajouter(grilleCantons);
        ajouterCarte(contenu, carteCantons);

        // Journal
        Carte carteJournal = new Carte("JOURNAL");
        vueJournal = new VueJournal();
        carteJournal.ajouter(vueJournal);
        ajouterCarte(contenu, carteJournal);

        JScrollPane defilement = new JScrollPane(contenu);
        defilement.setBorder(null);
        defilement.getViewport().setBackground(Theme.FOND);
        defilement.getVerticalScrollBar().setUnitIncrement(14);
        defilement.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        defilement.getVerticalScrollBar().setUI(new BarreDefilementSombre());
        defilement.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        defilement.getVerticalScrollBar().setOpaque(false);
        add(defilement, BorderLayout.CENTER);

        rafraichir();
    }

    private static JLabel etiquette(String texte, Color couleur, float taille) {
        JLabel l = new JLabel(texte);
        l.setFont(Theme.police(taille));
        l.setForeground(couleur);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private static void ajouterCarte(JPanel contenu, Carte carte) {
        contenu.add(carte);
    }

    // ------------------------------------------------------------------
    // Mise à jour
    // ------------------------------------------------------------------

    public void selectionnerTrain(Train train) {
        this.trainCourant = train;
        if (train != null) {
            curseurVitesse.setValeur(train.getVitesse());
        }
        rafraichir();
    }

    public void rafraichir() {
        int nbAiguillages = 0;
        for (Troncon t : reseau.getTroncons()) {
            if (t instanceof Aiguillage) {
                nbAiguillages++;
            }
        }
        String resume = String.format("<html>%d tronçons  %d aiguillages<br>%d cantons   %d trains</html>",
                reseau.getTroncons().size(), nbAiguillages, reseau.getCantons().size(), reseau.getTrains().size());
        if (!resume.equals(lblResume.getText())) {
            lblResume.setText(resume);
        }

        synchroniserTrains();
        synchroniserControleTrain();
        synchroniserAiguillages();
        grilleCantons.mettreAJour();
        vueJournal.repaint();
        for (Component c : listeTrains.getComponents()) {
            c.repaint();
        }
    }

    private void synchroniserTrains() {
        List<Train> trains = new ArrayList<>(reseau.getTrains());
        if (trainCourant != null && !trains.contains(trainCourant)) {
            trainCourant = null;
        }
        if (trainCourant == null && !trains.isEmpty()) {
            trainCourant = trains.get(0);
            curseurVitesse.setValeur(trainCourant.getVitesse());
            panneauReseau.setTrainSelectionne(trainCourant);
        }
        if (trains.equals(trainsAffiches)) {
            return;
        }
        trainsAffiches = trains;
        listeTrains.removeAll();
        if (trains.isEmpty()) {
            listeTrains.add(etiquette("Aucun train : outil « Train » puis clic sur une voie", Theme.TEXTE_3, 11f));
        }
        for (Train t : trains) {
            LigneTrain ligne = new LigneTrain(t, train -> {
                selectionnerTrain(train);
                panneauReseau.setTrainSelectionne(train);
            });
            listeTrains.add(ligne);
        }
        listeTrains.revalidate();
        listeTrains.repaint();
    }

    private void synchroniserControleTrain() {
        boolean actif = trainCourant != null;
        curseurVitesse.setEnabled(actif);
        btnGarage.setEnabled(actif);
        btnRetirer.setEnabled(actif);
        if (actif) {
            lblTrainSelectionne.setText(trainCourant.getId() + "  " + trainCourant.getPlanHoraire().getDescription().toUpperCase());
            lblTrainSelectionne.setForeground(Theme.couleurTrain(trainCourant));
        } else {
            lblTrainSelectionne.setText("Aucun train");
            lblTrainSelectionne.setForeground(Theme.TEXTE_3);
        }
    }

    private void synchroniserAiguillages() {
        List<Aiguillage> aiguillages = new ArrayList<>();
        for (Troncon t : reseau.getTroncons()) {
            if (t instanceof Aiguillage) {
                aiguillages.add((Aiguillage) t);
            }
        }
        if (!aiguillages.equals(aiguillagesAffiches)) {
            aiguillagesAffiches = aiguillages;
            zoneAiguillages.removeAll();
            if (aiguillages.isEmpty()) {
                zoneAiguillages.add(etiquette("Aucun aiguillage", Theme.TEXTE_3, 11f));
            }
            for (Aiguillage a : aiguillages) {
                JButton b = BoutonPlat.creer("", null, null);
                b.setFont(Theme.policeMono(11f));
                b.setBorder(new EmptyBorder(3, 7, 3, 7));
                b.addActionListener(e -> {
                    panneauReseau.afficherMessage(controleurReseau.basculer(a));
                    panneauReseau.rafraichir();
                });
                zoneAiguillages.add(b);
            }
            zoneAiguillages.revalidate();
            zoneAiguillages.repaint();
        }
        Component[] boutons = zoneAiguillages.getComponents();
        for (int i = 0; i < aiguillages.size() && i < boutons.length; i++) {
            if (boutons[i] instanceof JButton) {
                Aiguillage a = aiguillages.get(i);
                Canton c = a.getCanton();
                boolean verrou = c != null && c.getOccupant() != null;
                JButton b = (JButton) boutons[i];
                String texte = String.format("%s %d/%d%s", a.getId(), a.getPositionActive() + 1, a.getNbEntrees(),
                        verrou ? " E" : "");
                if (!texte.equals(b.getText())) {
                    b.setText(texte);
                }
                b.setToolTipText(verrou ? "Enclenché (réservé par " + c.getOccupant().getId() + ")" : "Cliquer pour basculer");
            }
        }
    }

    // ------------------------------------------------------------------
    // Composants
    // ------------------------------------------------------------------

    /** Barre de défilement fine et sombre, assortie au thème. */
    private static final class BarreDefilementSombre extends BasicScrollBarUI {
        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            g.setColor(Theme.FOND);
            g.fillRect(r.x, r.y, r.width, r.height);
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.lisser(g2);
            g2.setColor(isThumbRollover() ? Theme.TEXTE_3 : Theme.BORDURE);
            g2.fillRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4);
            g2.dispose();
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return boutonVide();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return boutonVide();
        }

        private static JButton boutonVide() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }
    }

    /** Section du panneau : un titre et un filet de séparation. */
    private static final class Carte extends JPanel {
        Carte(String titre) {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(new EmptyBorder(8, 12, 12, 12));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            JLabel l = new JLabel(titre);
            l.setFont(Theme.policeMonoGras(10.5f));
            l.setForeground(Theme.TEXTE_3);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(l);
            add(Box.createVerticalStrut(8));
        }

        void ajouter(Component c) {
            if (c instanceof JComponent) {
                ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            }
            add(c);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(Theme.BORDURE);
            g.drawLine(0, 0, getWidth(), 0);
        }
    }

    /** Ligne d'un train : couleur, état, vitesse, horaire et usure. */
    private final class LigneTrain extends JComponent {
        private final Train train;

        LigneTrain(Train train, Consumer<Train> onClic) {
            this.train = train;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    onClic.accept(train);
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(LARGEUR - 30, 50);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 50);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            int w = getWidth();
            Color couleur = Theme.couleurTrain(train);
            boolean selectionne = train == trainCourant;
            Train.Etat etat = train.getEtat();

            g2.setColor(selectionne ? Theme.CARTE_SURVOL : Theme.FOND);
            g2.fillRect(0, 0, w, 49);
            g2.setColor(Theme.CARTE);
            g2.drawLine(0, 49, w, 49);
            if (selectionne) {
                g2.setColor(Theme.ACCENT);
                g2.fillRect(0, 0, 2, 49);
            }
            Theme.lisser(g2);

            // Case du train (comme sur le plan)
            g2.setFont(Theme.policeMonoGras(11.5f));
            int lCase = g2.getFontMetrics().stringWidth("XXXXX") + 8;
            g2.setColor(Theme.FOND_PLAN);
            g2.fillRect(8, 6, lCase, 17);
            g2.setColor(Theme.BORDURE);
            g2.drawRect(8, 6, lCase, 17);
            g2.setColor(couleur);
            g2.drawString(train.getId(), 12, 19);

            // Plan, vitesse, état
            g2.setFont(Theme.policeMono(10.5f));
            g2.setColor(Theme.TEXTE_3);
            g2.drawString(train.getPlanHoraire().getDescription().toUpperCase(), lCase + 16, 18);
            g2.setFont(Theme.policeMono(11f));
            g2.setColor(Theme.TEXTE);
            String vitesse = String.format("%3.0f/%3.0f", train.getVitesseEffective(), Math.max(1, train.getVitesse()));
            g2.drawString(vitesse, w - g2.getFontMetrics().stringWidth(vitesse) - 10, 18);

            g2.setFont(Theme.policeMono(10.5f));
            g2.setColor(Theme.couleurEtat(etat));
            String libelle = etat.getLibelle().toUpperCase();
            g2.drawString(libelle, 12, 39);

            // Horaire ou usure, à droite
            g2.setColor(Theme.TEXTE_2);
            String horaire = ligneHoraire();
            int xh = 12 + g2.getFontMetrics().stringWidth(libelle) + 12;
            int lMax = w - xh - 70;
            while (horaire.length() > 3 && g2.getFontMetrics().stringWidth(horaire) > lMax) {
                horaire = horaire.substring(0, horaire.length() - 1);
            }
            g2.drawString(horaire, xh, 39);
            if (!Double.isInfinite(train.getSeuilUsure())) {
                double u = Math.min(1, train.getUsure() / train.getSeuilUsure());
                int ux = w - 58;
                g2.setColor(Theme.FOND_PLAN);
                g2.fillRect(ux, 33, 48, 6);
                g2.setColor(Theme.BORDURE);
                g2.drawRect(ux, 33, 48, 6);
                g2.setColor(u > 0.85 ? Theme.ROUGE : Theme.TEXTE_3);
                g2.fillRect(ux + 1, 34, (int) (47 * u), 5);
            }
            g2.dispose();
        }

        private String ligneHoraire() {
            PlanHoraire plan = train.getPlanHoraire();
            PlanHoraire.Arret prochain = plan.getProchainArret();
            if (train.estBesoinReparation() && train.getEtat() != Train.Etat.EN_REPARATION) {
                return "vers atelier";
            }
            if (prochain == null) {
                return plan.estDirect() ? "sans arrêt" : "omnibus";
            }
            double ecart = plan.getDernierEcart();
            String retard = Double.isNaN(ecart) ? "" : (ecart > 0.5 ? String.format(" +%.1fs", ecart) : " OK");
            return String.format("%s %.0fs%s", prochain.getGare(), plan.getDepartPrevuProchainArret(), retard)
                    .replace(',', '.');
        }
    }

    /** Cases des cantons : rouge = zone occupée, blanc = réservée d'avance (itinéraire tracé). */
    private final class GrilleCantons extends JComponent {
        private int hauteur = 24;

        void mettreAJour() {
            int colonnes = Math.max(1, (LARGEUR - 50) / 70);
            int lignes = Math.max(1, (reseau.getCantons().size() + colonnes - 1) / colonnes);
            int h = lignes * 24;
            if (h != hauteur) {
                hauteur = h;
                revalidate();
            }
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(LARGEUR - 50, hauteur);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, hauteur);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.lisser(g2);
            List<Canton> cantons = reseau.getCantons();
            if (cantons.isEmpty()) {
                g2.setFont(Theme.police(11f));
                g2.setColor(Theme.TEXTE_3);
                g2.drawString("Calculés au démarrage de la simulation", 0, 15);
                g2.dispose();
                return;
            }
            int colonnes = Math.max(1, getWidth() / 70);
            double largeur = (getWidth() - (colonnes - 1) * 4.0) / colonnes;
            g2.setFont(Theme.policeMono(10.5f));
            for (int i = 0; i < cantons.size(); i++) {
                Canton c = cantons.get(i);
                int x = (int) ((i % colonnes) * (largeur + 4));
                int y = (i / colonnes) * 24;
                int lw = (int) largeur;
                Train occ = c.getOccupant();
                Troncon ou = (occ == null) ? null : occ.getTronconActuel();
                boolean present = ou != null && ou.getCanton() == c;
                Color fond = (occ == null) ? Theme.FOND_PLAN : (present ? Theme.OCCUPEE : Theme.ITINERAIRE);
                g2.setColor(fond);
                g2.fillRect(x, y, lw, 20);
                g2.setColor(Theme.BORDURE);
                g2.drawRect(x, y, lw, 20);
                String texte = (occ == null) ? c.getId() : c.getId() + " " + occ.getId();
                g2.setColor(occ == null ? Theme.TEXTE_3 : (present ? Color.WHITE : Theme.FOND_PLAN));
                while (texte.length() > 3 && g2.getFontMetrics().stringWidth(texte) > lw - 6) {
                    texte = texte.substring(0, texte.length() - 1);
                }
                g2.drawString(texte, x + (lw - g2.getFontMetrics().stringWidth(texte)) / 2f, y + 14f);
            }
            g2.dispose();
        }
    }

    /** Derniers événements du journal, colorés selon leur nature. */
    private final class VueJournal extends JComponent {
        private static final int LIGNES = 12;

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(LARGEUR - 30, LIGNES * 16 + 4);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, LIGNES * 16 + 4);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.lisser(g2);
            List<String> lignes = reseau.getJournal().dernieres(LIGNES);
            g2.setFont(Theme.policeMono(10f));
            if (lignes.isEmpty()) {
                g2.setColor(Theme.TEXTE_3);
                g2.drawString("Démarrez la simulation (Espace)", 0, 14);
            }
            int y = 13;
            for (String ligne : lignes) {
                Color c = Theme.TEXTE_2;
                if (ligne.contains("signal") || ligne.contains("attend")) {
                    c = Theme.ROUGE;
                } else if (ligne.contains("ralentit")) {
                    c = Theme.AMBRE;
                }
                g2.setColor(c);
                String texte = ligne;
                while (texte.length() > 4 && g2.getFontMetrics().stringWidth(texte) > getWidth()) {
                    texte = texte.substring(0, texte.length() - 2);
                }
                if (!texte.equals(ligne)) {
                    texte = texte + "…";
                }
                g2.drawString(texte, 0, y);
                y += 16;
            }
            g2.dispose();
        }
    }
}
