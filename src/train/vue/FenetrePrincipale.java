package train.vue;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import train.controle.ControleurReseau;
import train.controle.ControleurSimulation;
import train.modele.Reseau;

public class FenetrePrincipale extends JFrame {

    private final Reseau reseau;
    private final ControleurReseau controleurReseau;
    private final ControleurSimulation controleurSimulation;
    private final PanneauReseau panneauReseau;
    private final PanneauVueProfil panneauVueProfil;
    private final PanneauVueTrain panneauVueTrain;
    private final PanneauBord panneauBord;
    private final BarreOutils barreOutils;

    public FenetrePrincipale() {
        super("Gestion de Voies Ferrees");
        setSize(1280, 820);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        this.reseau = new Reseau();
        this.controleurReseau = new ControleurReseau(reseau);
        this.controleurReseau.chargerReseauDemo();
        this.panneauReseau = new PanneauReseau(reseau, controleurReseau);
        this.panneauVueProfil = new PanneauVueProfil(reseau);
        this.panneauVueTrain = new PanneauVueTrain(reseau);
        this.controleurSimulation = new ControleurSimulation(reseau, this::rafraichirTout);
        this.panneauBord = new PanneauBord(reseau, controleurSimulation, panneauReseau);
        this.barreOutils = new BarreOutils(controleurReseau, controleurSimulation, panneauReseau);

        this.panneauReseau.setOnTrainSelectionne(train -> {
            panneauBord.selectionnerTrain(train);
            panneauVueTrain.setTrainSuivi(train);
        });
        this.panneauBord.setOnTrainSelectionne(panneauVueTrain::setTrainSuivi);
        this.panneauReseau.setOnReseauModifie(this::rafraichirTout);
        this.barreOutils.setOnReseauChange(this::rafraichirTout);

        JTabbedPane ongletsVues = new JTabbedPane();
        ongletsVues.addTab("Vue Réseau (dessus)", IconesOutils.pourAction("DEMO"), panneauReseau);
        ongletsVues.addTab("Vue de profil", IconesOutils.pourAction("TRONCON_DROIT"), panneauVueProfil);
        ongletsVues.addTab("Vue de train (cabine)", IconesOutils.pourAction("TRAIN"), panneauVueTrain);

        add(barreOutils, BorderLayout.NORTH);
        add(ongletsVues, BorderLayout.CENTER);
        add(panneauBord, BorderLayout.EAST);

        configurerRaccourcis();
    }

    private void rafraichirTout() {
        panneauReseau.rafraichir();
        panneauVueProfil.rafraichir();
        panneauVueTrain.rafraichir();
        panneauBord.rafraichir();
    }

    private void configurerRaccourcis() {
        var inputMap = getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        var actionMap = getRootPane().getActionMap();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_R, 0), "pivoter");
        actionMap.put("pivoter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                controleurReseau.pivoter(1);
                panneauReseau.rafraichir();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_I, 0), "inverser");
        actionMap.put("inverser", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                controleurReseau.inverserSensCourbe();
                panneauReseau.rafraichir();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "toggleSimulation");
        actionMap.put("toggleSimulation", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (controleurSimulation.estEnCours()) {
                    controleurSimulation.arreter();
                } else {
                    controleurSimulation.demarrer();
                }
                rafraichirTout();
            }
        });
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new FenetrePrincipale().setVisible(true));
    }
}
