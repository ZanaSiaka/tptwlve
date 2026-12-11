package train.vue;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import train.controle.ControleurReseau;
import train.controle.ControleurSimulation;
import train.controle.ModeOutil;

/**
 * Barre supérieure : titre et commandes de simulation sur la première ligne,
 * outils de construction sur la seconde.
 */
public class BarreOutils extends JPanel {

    private final ControleurReseau controleurReseau;
    private final ControleurSimulation controleurSimulation;
    private final PanneauReseau panneauReseau;
    private Runnable onReseauChange;
    private final JButton btnLecture;

    public BarreOutils(ControleurReseau controleurReseau,
                       ControleurSimulation controleurSimulation,
                       PanneauReseau panneauReseau) {
        this.controleurReseau = controleurReseau;
        this.controleurSimulation = controleurSimulation;
        this.panneauReseau = panneauReseau;
        setLayout(new BorderLayout());
        setOpaque(true);
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDURE));

        // Ligne 1 : titre + simulation + fichiers
        JPanel ligne1 = new JPanel(new BorderLayout());
        ligne1.setOpaque(false);
        ligne1.setBorder(new EmptyBorder(8, 12, 5, 12));

        JPanel titre = new JPanel();
        titre.setOpaque(false);
        titre.setLayout(new javax.swing.BoxLayout(titre, javax.swing.BoxLayout.Y_AXIS));
        JLabel nom = new JLabel("POSTE DE CIRCULATION  ·  TCO");
        nom.setFont(Theme.policeMonoGras(13f));
        nom.setForeground(Theme.TEXTE_2);
        titre.add(nom);
        ligne1.add(titre, BorderLayout.WEST);

        JPanel commandes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        commandes.setOpaque(false);
        btnLecture = BoutonPlat.creer("Démarrer", new Icone(Icone.Type.LECTURE, 13), Theme.VERT);
        btnLecture.setFont(Theme.policeGras(12f));
        btnLecture.setPreferredSize(new Dimension(112, 28));
        btnLecture.addActionListener(e -> basculerSimulation());
        JButton btnDemo = BoutonPlat.creer("Réseau démo", null, null);
        btnDemo.addActionListener(e -> {
            controleurSimulation.reinitialiser();
            controleurReseau.chargerReseauDemo();
            panneauReseau.ajusterVue();
            notifierChangement();
        });
        JButton btnEffacer = BoutonPlat.creer("Vider", null, null);
        btnEffacer.addActionListener(e -> {
            controleurSimulation.reinitialiser();
            controleurReseau.effacerTout();
            notifierChangement();
        });
        JButton btnOuvrir = BoutonPlat.creer("Ouvrir…", null, null);
        btnOuvrir.addActionListener(e -> chargerReseau());
        JButton btnEnregistrer = BoutonPlat.creer("Enregistrer…", null, null);
        btnEnregistrer.addActionListener(e -> sauvegarderReseau());
        JButton btnCadrer = BoutonPlat.creer("Cadrer", null, null);
        btnCadrer.addActionListener(e -> panneauReseau.ajusterVue());

        commandes.add(btnDemo);
        commandes.add(btnEffacer);
        commandes.add(btnOuvrir);
        commandes.add(btnEnregistrer);
        commandes.add(btnCadrer);
        commandes.add(Box.createHorizontalStrut(8));
        commandes.add(btnLecture);
        ligne1.add(commandes, BorderLayout.EAST);

        // Ligne 2 : outils
        JPanel ligne2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 3, 0));
        ligne2.setOpaque(false);
        ligne2.setBorder(new EmptyBorder(2, 8, 8, 12));
        ButtonGroup groupe = new ButtonGroup();
        ajouterOutil(ligne2, groupe, "Sélection", Icone.Type.SELECTION, ModeOutil.SELECTION, true);
        ligne2.add(separateur());
        ajouterOutil(ligne2, groupe, "Droit", Icone.Type.DROIT, ModeOutil.TRONCON_DROIT, false);
        ajouterOutil(ligne2, groupe, "Courbe 1/8", Icone.Type.COURBE, ModeOutil.TRONCON_COURBE, false);
        ajouterOutil(ligne2, groupe, "2x1", Icone.Type.AIGUILLAGE_2, ModeOutil.AIGUILLAGE_2X1, false);
        ajouterOutil(ligne2, groupe, "3x1", Icone.Type.AIGUILLAGE_3, ModeOutil.AIGUILLAGE_3X1, false);
        ajouterOutil(ligne2, groupe, "4x1", Icone.Type.AIGUILLAGE_4, ModeOutil.AIGUILLAGE_4X1, false);
        ajouterOutil(ligne2, groupe, "Gare", Icone.Type.GARE, ModeOutil.GARE, false);
        ajouterOutil(ligne2, groupe, "Garage", Icone.Type.GARAGE, ModeOutil.GARAGE, false);
        ligne2.add(separateur());
        ajouterOutil(ligne2, groupe, "Train", Icone.Type.TRAIN, ModeOutil.TRAIN, false);
        ajouterOutil(ligne2, groupe, "Supprimer", Icone.Type.SUPPRIMER, ModeOutil.SUPPRIMER, false);
        ligne2.add(separateur());
        JButton btnPivoter = BoutonPlat.creer("Pivoter", null, null);
        btnPivoter.setToolTipText("Pivoter l'outil de 45° (R)");
        btnPivoter.addActionListener(e -> {
            controleurReseau.pivoter(1);
            panneauReseau.rafraichir();
        });
        JButton btnInverser = BoutonPlat.creer("Inverser", null, null);
        btnInverser.setToolTipText("Inverser le sens de la courbe ou de la déviation (I)");
        btnInverser.addActionListener(e -> {
            controleurReseau.inverserSensCourbe();
            panneauReseau.rafraichir();
        });
        ligne2.add(btnPivoter);
        ligne2.add(btnInverser);

        add(ligne1, BorderLayout.NORTH);
        add(ligne2, BorderLayout.SOUTH);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setColor(Theme.FOND);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }

    private Component separateur() {
        JPanel s = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                g.setColor(Theme.BORDURE);
                g.fillRect(getWidth() / 2, 4, 1, getHeight() - 8);
            }
        };
        s.setOpaque(false);
        s.setPreferredSize(new Dimension(11, 30));
        return s;
    }

    private void ajouterOutil(JPanel barre, ButtonGroup groupe, String libelle, Icone.Type icone,
                              ModeOutil outil, boolean actif) {
        JToggleButton b = BoutonPlat.creerOutil(libelle, new Icone(icone, 15));
        b.setSelected(actif);
        b.addActionListener(e -> {
            controleurReseau.setOutilActif(outil);
            panneauReseau.rafraichir();
        });
        groupe.add(b);
        barre.add(b);
    }

    public void setOnReseauChange(Runnable onReseauChange) {
        this.onReseauChange = onReseauChange;
    }

    /** Démarre ou met en pause la simulation (bouton et touche Espace). */
    public void basculerSimulation() {
        if (controleurSimulation.estEnCours()) {
            controleurSimulation.arreter();
        } else {
            controleurSimulation.demarrer();
        }
        notifierChangement();
    }

    /** Met le bouton Démarrer/Pause en accord avec l'état de la simulation. */
    public void mettreAJour() {
        boolean enCours = controleurSimulation.estEnCours();
        String texte = enCours ? "Pause" : "Démarrer";
        if (!texte.equals(btnLecture.getText())) {
            btnLecture.setText(texte);
            btnLecture.setIcon(new Icone(enCours ? Icone.Type.PAUSE : Icone.Type.LECTURE, 13));
        }
    }

    private void notifierChangement() {
        mettreAJour();
        panneauReseau.rafraichir();
        if (onReseauChange != null) {
            onReseauChange.run();
        }
    }

    private void sauvegarderReseau() {
        JFileChooser selecteur = new JFileChooser();
        if (selecteur.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                controleurReseau.sauvegarder(selecteur.getSelectedFile());
                panneauReseau.afficherMessage("Réseau enregistré : " + selecteur.getSelectedFile().getName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Erreur lors de la sauvegarde : " + ex.getMessage(),
                        "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void chargerReseau() {
        JFileChooser selecteur = new JFileChooser();
        if (selecteur.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                controleurSimulation.reinitialiser();
                controleurReseau.charger(selecteur.getSelectedFile());
                panneauReseau.ajusterVue();
                notifierChangement();
            } catch (IOException | RuntimeException ex) {
                JOptionPane.showMessageDialog(this, "Erreur lors du chargement : " + ex.getMessage(),
                        "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
