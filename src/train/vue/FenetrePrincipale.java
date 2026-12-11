package train.vue;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import train.controle.ControleurReseau;
import train.controle.ControleurSimulation;
import train.modele.Reseau;

/**
 * Fenêtre principale : barre d'outils en haut, plan du réseau au centre, tableau de bord à droite.
 * Raccourcis : Espace = démarrer/pause, R = pivoter, I = inverser, F = cadrer la vue.
 */
public class FenetrePrincipale extends JFrame {

    private final Reseau reseau;
    private final ControleurReseau controleurReseau;
    private final ControleurSimulation controleurSimulation;
    private final PanneauReseau panneauReseau;
    private final PanneauBord panneauBord;
    private final BarreOutils barreOutils;

    public FenetrePrincipale() {
        super("Poste de circulation — Gestion concurrente de voies ferrées");
        setSize(1440, 880);
        setMinimumSize(new java.awt.Dimension(1100, 680));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Theme.FOND);
        setLayout(new BorderLayout());

        this.reseau = new Reseau();
        this.controleurReseau = new ControleurReseau(reseau);
        this.controleurReseau.chargerReseauDemo();
        this.panneauReseau = new PanneauReseau(reseau, controleurReseau);
        this.controleurSimulation = new ControleurSimulation(reseau, this::rafraichirTout);
        this.controleurReseau.setControleurSimulation(controleurSimulation);
        this.panneauReseau.setControleurSimulation(controleurSimulation);
        this.panneauBord = new PanneauBord(reseau, controleurSimulation, controleurReseau, panneauReseau);
        this.barreOutils = new BarreOutils(controleurReseau, controleurSimulation, panneauReseau);

        this.panneauReseau.setOnTrainSelectionne(panneauBord::selectionnerTrain);
        this.panneauReseau.setOnReseauModifie(panneauBord::rafraichir);
        this.barreOutils.setOnReseauChange(panneauBord::rafraichir);

        add(barreOutils, BorderLayout.NORTH);
        add(panneauReseau, BorderLayout.CENTER);
        add(panneauBord, BorderLayout.EAST);

        configurerRaccourcis();
    }

    private void rafraichirTout() {
        barreOutils.mettreAJour();
        panneauReseau.rafraichir();
        panneauBord.rafraichir();
    }

    private void raccourci(int touche, String nom, Runnable action) {
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(touche, 0), nom);
        getRootPane().getActionMap().put(nom, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private void configurerRaccourcis() {
        raccourci(KeyEvent.VK_R, "pivoter", () -> {
            controleurReseau.pivoter(1);
            panneauReseau.rafraichir();
        });
        raccourci(KeyEvent.VK_I, "inverser", () -> {
            controleurReseau.inverserSensCourbe();
            panneauReseau.rafraichir();
        });
        raccourci(KeyEvent.VK_F, "cadrer", panneauReseau::ajusterVue);
        raccourci(KeyEvent.VK_SPACE, "simulation", barreOutils::basculerSimulation);
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("apple.awt.application.appearance", "NSAppearanceNameDarkAqua");
        SwingUtilities.invokeLater(() -> new FenetrePrincipale().setVisible(true));
    }
}
