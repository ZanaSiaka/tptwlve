package train.vue;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import train.controle.ControleurSimulation;
import train.modele.Aiguillage;
import train.modele.Canton;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;

/**
 * Tableau de bord latéral interactif affichant l'état en direct des trains,
 * des aiguillages et des cantons, avec réglage de vitesse en temps réel.
 */
public class PanneauBord extends JPanel {

    private final Reseau reseau;
    private final ControleurSimulation controleurSimulation;
    private final PanneauReseau panneauReseau;

    private final JLabel lblStatut;
    private final JLabel lblCompteurs;
    private final JComboBox<String> comboTrains;
    private final JLabel lblEtatTrain;
    private final JSlider sliderVitesse;
    private final JButton btnSupprimerTrain;
    private final JPanel zoneAiguillages;
    private final JPanel zoneCantons;

    private Train trainCourant;
    private Consumer<Train> onTrainSelectionne;
    private boolean miseAJourInterne = false;
    private int dernierNbTrains = -1;
    private int dernierNbAiguillages = -1;
    private int dernierNbCantons = -1;

    public PanneauBord(Reseau reseau, ControleurSimulation controleurSimulation, PanneauReseau panneauReseau) {
        this.reseau = reseau;
        this.controleurSimulation = controleurSimulation;
        this.panneauReseau = panneauReseau;

        setPreferredSize(new Dimension(270, 0));
        setBackground(new Color(241, 245, 249));
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(203, 213, 225)));
        setLayout(new BorderLayout(0, 8));

        JPanel contenu = new JPanel();
        contenu.setLayout(new BoxLayout(contenu, BoxLayout.Y_AXIS));
        contenu.setBackground(new Color(241, 245, 249));
        contenu.setBorder(new EmptyBorder(10, 10, 10, 10));

        // 1. Section État global
        JPanel carteStatut = creerCarte("Simulation");
        lblStatut = new JLabel("ARRÊTÉE");
        lblStatut.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblCompteurs = new JLabel("0 tronçons | 0 trains");
        lblCompteurs.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblCompteurs.setForeground(new Color(71, 85, 105));
        carteStatut.add(lblStatut);
        carteStatut.add(Box.createVerticalStrut(4));
        carteStatut.add(lblCompteurs);
        contenu.add(carteStatut);
        contenu.add(Box.createVerticalStrut(8));

        // 2. Section Contrôle train
        JPanel carteTrain = creerCarte("Contrôle du train");
        comboTrains = new JComboBox<>();
        comboTrains.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        comboTrains.addActionListener(e -> {
            if (!miseAJourInterne) {
                selectionnerDepuisCombo();
            }
        });
        lblEtatTrain = new JLabel("Aucun train sélectionné");
        lblEtatTrain.setFont(new Font("SansSerif", Font.PLAIN, 11));

        sliderVitesse = new JSlider(20, 220, 90);
        sliderVitesse.setMajorTickSpacing(50);
        sliderVitesse.setPaintTicks(true);
        sliderVitesse.setOpaque(false);
        sliderVitesse.addChangeListener(e -> {
            if (!miseAJourInterne && trainCourant != null) {
                trainCourant.setVitesse(sliderVitesse.getValue());
                mettreAJourLibelleTrain();
            }
        });

        btnSupprimerTrain = new JButton("Retirer ce train");
        btnSupprimerTrain.addActionListener(e -> {
            if (trainCourant != null) {
                reseau.supprimerTrain(trainCourant);
                trainCourant = null;
                panneauReseau.setTrainSelectionne(null);
                rafraichir();
            }
        });

        carteTrain.add(comboTrains);
        carteTrain.add(Box.createVerticalStrut(6));
        carteTrain.add(lblEtatTrain);
        carteTrain.add(Box.createVerticalStrut(4));
        carteTrain.add(sliderVitesse);
        carteTrain.add(Box.createVerticalStrut(4));
        carteTrain.add(btnSupprimerTrain);
        contenu.add(carteTrain);
        contenu.add(Box.createVerticalStrut(8));

        // 3. Section Aiguillages
        JPanel carteAiguillages = creerCarte("Aiguillages");
        zoneAiguillages = new JPanel(new GridLayout(0, 1, 4, 4));
        zoneAiguillages.setOpaque(false);
        carteAiguillages.add(zoneAiguillages);
        contenu.add(carteAiguillages);
        contenu.add(Box.createVerticalStrut(8));

        // 4. Section Cantons
        JPanel carteCantons = creerCarte("Cantons (voie unique)");
        zoneCantons = new JPanel(new GridLayout(0, 1, 3, 3));
        zoneCantons.setOpaque(false);
        carteCantons.add(zoneCantons);
        contenu.add(carteCantons);

        JScrollPane scroll = new JScrollPane(contenu);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(12);
        add(scroll, BorderLayout.CENTER);

        rafraichir();
    }

    private JPanel creerCarte(String titre) {
        JPanel carte = new JPanel();
        carte.setLayout(new BoxLayout(carte, BoxLayout.Y_AXIS));
        carte.setBackground(Color.WHITE);
        carte.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                new EmptyBorder(8, 10, 8, 10)));
        JLabel lblTitre = new JLabel(titre);
        lblTitre.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblTitre.setForeground(new Color(30, 41, 59));
        carte.add(lblTitre);
        carte.add(Box.createVerticalStrut(6));
        return carte;
    }

    public void setOnTrainSelectionne(Consumer<Train> onTrainSelectionne) {
        this.onTrainSelectionne = onTrainSelectionne;
    }

    public void selectionnerTrain(Train train) {
        this.trainCourant = train;
        rafraichir();
    }

    private void selectionnerDepuisCombo() {
        int idx = comboTrains.getSelectedIndex();
        List<Train> trains = reseau.getTrains();
        if (idx >= 0 && idx < trains.size()) {
            trainCourant = trains.get(idx);
            panneauReseau.setTrainSelectionne(trainCourant);
            if (onTrainSelectionne != null) {
                onTrainSelectionne.accept(trainCourant);
            }
            mettreAJourControlesTrain();
        }
    }

    public void rafraichir() {
        boolean enCours = controleurSimulation.estEnCours();
        lblStatut.setText(enCours ? "● EN COURS" : "○ ARRÊTÉE");
        lblStatut.setForeground(enCours ? new Color(22, 163, 74) : new Color(100, 116, 139));
        lblCompteurs.setText(reseau.getTroncons().size() + " tronçons | "
                + reseau.getCantons().size() + " cantons | "
                + reseau.getTrains().size() + " trains");

        synchroniserTrains();
        mettreAJourLibelleTrain();
        synchroniserAiguillages();
        synchroniserCantons();
    }

    private void synchroniserTrains() {
        List<Train> trains = reseau.getTrains();
        if (trains.size() != dernierNbTrains) {
            dernierNbTrains = trains.size();
            miseAJourInterne = true;
            comboTrains.removeAllItems();
            for (Train t : trains) {
                comboTrains.addItem(t.getId());
            }
            if (trainCourant == null && !trains.isEmpty()) {
                trainCourant = trains.get(0);
                panneauReseau.setTrainSelectionne(trainCourant);
            } else if (trainCourant != null && !trains.contains(trainCourant)) {
                trainCourant = trains.isEmpty() ? null : trains.get(0);
            }
            mettreAJourControlesTrain();
            miseAJourInterne = false;
        } else if (trainCourant != null) {
            int idx = trains.indexOf(trainCourant);
            if (idx >= 0 && comboTrains.getSelectedIndex() != idx) {
                miseAJourInterne = true;
                comboTrains.setSelectedIndex(idx);
                mettreAJourControlesTrain();
                miseAJourInterne = false;
            }
        }
    }

    private void mettreAJourControlesTrain() {
        boolean actif = (trainCourant != null);
        sliderVitesse.setEnabled(actif);
        btnSupprimerTrain.setEnabled(actif);
        if (actif) {
            sliderVitesse.setValue((int) Math.round(trainCourant.getVitesse()));
        }
    }

    private void mettreAJourLibelleTrain() {
        if (trainCourant == null) {
            lblEtatTrain.setText("Aucun train sur le réseau");
            return;
        }
        String etat = trainCourant.estEnAttenteCanton()
                ? "En attente (canton)"
                : (trainCourant.estEnRalentissementAnticipe() ? "Ralenti (anticipation)" : "Normal");
        lblEtatTrain.setText(String.format("Vitesse: %.0f / %.0f px/s — %s",
                trainCourant.getVitesseEffective(), trainCourant.getVitesse(), etat));
    }

    private void synchroniserAiguillages() {
        List<Aiguillage> aiguillages = new ArrayList<>();
        for (Troncon t : reseau.getTroncons()) {
            if (t instanceof Aiguillage) {
                aiguillages.add((Aiguillage) t);
            }
        }
        if (aiguillages.size() != dernierNbAiguillages || zoneAiguillages.getComponentCount() != aiguillages.size()) {
            dernierNbAiguillages = aiguillages.size();
            zoneAiguillages.removeAll();
            if (aiguillages.isEmpty()) {
                JLabel vide = new JLabel("Aucun aiguillage");
                vide.setFont(new Font("SansSerif", Font.ITALIC, 11));
                vide.setForeground(new Color(148, 163, 184));
                zoneAiguillages.add(vide);
            } else {
                for (Aiguillage a : aiguillages) {
                    JPanel ligne = new JPanel(new BorderLayout(4, 0));
                    ligne.setOpaque(false);

                    JButton btn = new JButton();
                    btn.addActionListener(e -> {
                        a.basculer();
                        panneauReseau.rafraichir();
                        rafraichir();
                    });

                    JToggleButton btnAuto = new JToggleButton(a.estModeAutomatique() ? "Auto" : "Manuel",
                            a.estModeAutomatique());
                    btnAuto.setFont(new Font("SansSerif", Font.PLAIN, 10));
                    btnAuto.addActionListener(e -> {
                        a.setModeAutomatique(btnAuto.isSelected());
                        btnAuto.setText(btnAuto.isSelected() ? "Auto" : "Manuel");
                        panneauReseau.rafraichir();
                    });

                    ligne.add(btn, BorderLayout.CENTER);
                    ligne.add(btnAuto, BorderLayout.EAST);
                    zoneAiguillages.add(ligne);
                }
            }
            zoneAiguillages.revalidate();
            zoneAiguillages.repaint();
        }
        for (int i = 0; i < aiguillages.size() && i < zoneAiguillages.getComponentCount(); i++) {
            if (zoneAiguillages.getComponent(i) instanceof JPanel) {
                JPanel ligne = (JPanel) zoneAiguillages.getComponent(i);
                Aiguillage a = aiguillages.get(i);
                if (ligne.getComponentCount() >= 2) {
                    JButton btn = (JButton) ligne.getComponent(0);
                    btn.setText(a.getId() + " (" + a.getNbEntrees() + "x1) : "
                            + (a.getPositionActive() + 1) + "/" + a.getNbEntrees());
                    JToggleButton btnAuto = (JToggleButton) ligne.getComponent(1);
                    btnAuto.setSelected(a.estModeAutomatique());
                    btnAuto.setText(a.estModeAutomatique() ? "Auto" : "Manuel");
                }
            }
        }
    }

    private void synchroniserCantons() {
        List<Canton> cantons = reseau.getCantons();
        if (cantons.size() != dernierNbCantons) {
            dernierNbCantons = cantons.size();
            zoneCantons.removeAll();
            if (cantons.isEmpty()) {
                JLabel vide = new JLabel("Calculés au démarrage");
                vide.setFont(new Font("SansSerif", Font.ITALIC, 11));
                vide.setForeground(new Color(148, 163, 184));
                zoneCantons.add(vide);
            } else {
                for (int i = 0; i < cantons.size(); i++) {
                    JLabel lbl = new JLabel();
                    lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
                    zoneCantons.add(lbl);
                }
            }
            zoneCantons.revalidate();
            zoneCantons.repaint();
        }
        for (int i = 0; i < cantons.size() && i < zoneCantons.getComponentCount(); i++) {
            if (zoneCantons.getComponent(i) instanceof JLabel) {
                Canton c = cantons.get(i);
                Train occ = c.getOccupant();
                JLabel lbl = (JLabel) zoneCantons.getComponent(i);
                if (occ == null) {
                    lbl.setText("● " + c.getId() + " : Libre (" + c.getTroncons().size() + " tr.)");
                    lbl.setForeground(new Color(22, 163, 74));
                } else {
                    lbl.setText("● " + c.getId() + " : Occupé (" + occ.getId() + ")");
                    lbl.setForeground(new Color(234, 88, 12));
                }
            }
        }
    }
}
