package train.vue;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class FenetrePrincipale extends JFrame {

    public FenetrePrincipale() {
        super("Gestion de Voies Ferrees");
        setSize(1000, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new FenetrePrincipale().setVisible(true));
    }
}