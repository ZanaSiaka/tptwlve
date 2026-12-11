package train.vue;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import train.controle.ControleurReseau;
import train.controle.ControleurSimulation;
import train.controle.ModeOutil;

/**
 * Barre d'outils sur deux lignes regroupant les modes d'édition, la sauvegarde et les contrôles de simulation.
 */
public class BarreOutils extends JPanel {

    private final ControleurReseau controleurReseau;
    private final ControleurSimulation controleurSimulation;
    private final PanneauReseau panneauReseau;
    private Runnable onReseauChange;

    public BarreOutils(ControleurReseau controleurReseau,
                       ControleurSimulation controleurSimulation,
                       PanneauReseau panneauReseau) {
        this.controleurReseau = controleurReseau;
        this.controleurSimulation = controleurSimulation;
        this.panneauReseau = panneauReseau;
        setLayout(new GridLayout(2, 1));
        initialiserBoutons();
    }

    public void setOnReseauChange(Runnable onReseauChange) {
        this.onReseauChange = onReseauChange;
    }

    private void notifierChangement() {
        panneauReseau.rafraichir();
        if (onReseauChange != null) {
            onReseauChange.run();
        }
    }

    private void initialiserBoutons() {
        JToolBar barreEdition = new JToolBar();
        barreEdition.setFloatable(false);

        ButtonGroup groupeOutils = new ButtonGroup();
        ajouterBoutonOutil(barreEdition, "Sélection", ModeOutil.SELECTION, groupeOutils, true);
        ajouterBoutonOutil(barreEdition, "Tronçon droit", ModeOutil.TRONCON_DROIT, groupeOutils, false);
        ajouterBoutonOutil(barreEdition, "Courbe 1/8", ModeOutil.TRONCON_COURBE, groupeOutils, false);
        ajouterBoutonOutil(barreEdition, "Aiguillage 2x1", ModeOutil.AIGUILLAGE_2X1, groupeOutils, false);
        ajouterBoutonOutil(barreEdition, "Aiguillage 3x1", ModeOutil.AIGUILLAGE_3X1, groupeOutils, false);
        ajouterBoutonOutil(barreEdition, "Aiguillage 4x1", ModeOutil.AIGUILLAGE_4X1, groupeOutils, false);
        ajouterBoutonOutil(barreEdition, "Gare", ModeOutil.GARE, groupeOutils, false);
        ajouterBoutonOutil(barreEdition, "Garage", ModeOutil.GARAGE, groupeOutils, false);
        ajouterBoutonOutil(barreEdition, "Train", ModeOutil.TRAIN, groupeOutils, false);
        ajouterBoutonOutil(barreEdition, "Supprimer", ModeOutil.SUPPRIMER, groupeOutils, false);

        JToolBar barreActions = new JToolBar();
        barreActions.setFloatable(false);

        JButton btnPivoter = new JButton("Pivoter 45°", IconesOutils.pourAction("PIVOTER"));
        btnPivoter.addActionListener(e -> {
            controleurReseau.pivoter(1);
            panneauReseau.rafraichir();
        });
        barreActions.add(btnPivoter);

        JButton btnInverser = new JButton("Inverser sens", IconesOutils.pourAction("INVERSER"));
        btnInverser.addActionListener(e -> {
            controleurReseau.inverserSensCourbe();
            panneauReseau.rafraichir();
        });
        barreActions.add(btnInverser);

        barreActions.addSeparator();

        JButton btnDemo = new JButton("Réseau démo", IconesOutils.pourAction("DEMO"));
        btnDemo.addActionListener(e -> {
            controleurSimulation.arreter();
            controleurReseau.chargerReseauDemo();
            notifierChangement();
        });
        barreActions.add(btnDemo);

        JButton btnEffacer = new JButton("Effacer", IconesOutils.pourAction("EFFACER"));
        btnEffacer.addActionListener(e -> {
            controleurSimulation.arreter();
            controleurReseau.effacerTout();
            notifierChangement();
        });
        barreActions.add(btnEffacer);

        JButton btnSauvegarder = new JButton("Sauvegarder", IconesOutils.pourAction("SAUVEGARDER"));
        btnSauvegarder.addActionListener(e -> sauvegarderReseau());
        barreActions.add(btnSauvegarder);

        JButton btnCharger = new JButton("Charger", IconesOutils.pourAction("CHARGER"));
        btnCharger.addActionListener(e -> chargerReseau());
        barreActions.add(btnCharger);

        barreActions.addSeparator();

        JButton btnDemarrer = new JButton("Démarrer", IconesOutils.pourAction("DEMARRER"));
        btnDemarrer.setFont(btnDemarrer.getFont().deriveFont(Font.BOLD));
        btnDemarrer.setForeground(new Color(22, 163, 74));
        btnDemarrer.addActionListener(e -> {
            controleurSimulation.demarrer();
            notifierChangement();
        });
        barreActions.add(btnDemarrer);

        JButton btnArreter = new JButton("Arrêter", IconesOutils.pourAction("ARRETER"));
        btnArreter.setFont(btnArreter.getFont().deriveFont(Font.BOLD));
        btnArreter.setForeground(new Color(220, 38, 38));
        btnArreter.addActionListener(e -> {
            controleurSimulation.arreter();
            notifierChangement();
        });
        barreActions.add(btnArreter);

        add(barreEdition);
        add(barreActions);
    }

    private void ajouterBoutonOutil(JToolBar barre, String libelle, ModeOutil outil,
                                    ButtonGroup groupe, boolean actif) {
        JToggleButton bouton = new JToggleButton(libelle, IconesOutils.pourOutil(outil), actif);
        bouton.addActionListener(e -> controleurReseau.setOutilActif(outil));
        groupe.add(bouton);
        barre.add(bouton);
    }

    private void sauvegarderReseau() {
        JFileChooser selecteur = new JFileChooser();
        if (selecteur.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                controleurReseau.sauvegarder(selecteur.getSelectedFile());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "Erreur lors de la sauvegarde : " + ex.getMessage(),
                        "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void chargerReseau() {
        JFileChooser selecteur = new JFileChooser();
        if (selecteur.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                controleurSimulation.arreter();
                controleurReseau.charger(selecteur.getSelectedFile());
                notifierChangement();
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this,
                        "Erreur lors du chargement : " + ex.getMessage(),
                        "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
