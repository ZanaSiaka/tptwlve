package train.controle;

import java.util.ArrayList;
import java.util.List;
import javax.swing.Timer;
import train.modele.Reseau;
import train.modele.Train;

/**
 * Contrôleur chargé de la simulation concurrente et du rafraîchissement Swing.
 */
public class ControleurSimulation {

    private final Reseau reseau;
    private boolean enCours;
    private final Timer timerAffichage;
    private final List<Thread> threadsTrains;

    public ControleurSimulation(Reseau reseau, Runnable onRafraichir) {
        this.reseau = reseau;
        this.enCours = false;
        this.threadsTrains = new ArrayList<>();
        this.timerAffichage = new Timer(30, e -> {
            if (onRafraichir != null) {
                onRafraichir.run();
            }
        });
    }

    public void demarrer() {
        if (enCours) {
            return;
        }
        reseau.construireCantonsAutomatiques();
        enCours = true;
        threadsTrains.clear();
        for (Train train : reseau.getTrains()) {
            Thread thread = new Thread(train, "Train-" + train.getId());
            threadsTrains.add(thread);
            thread.start();
        }
        timerAffichage.start();
    }

    public void arreter() {
        enCours = false;
        timerAffichage.stop();
        for (Train train : reseau.getTrains()) {
            train.arreter();
        }
        for (Thread thread : threadsTrains) {
            thread.interrupt();
        }
        threadsTrains.clear();
    }

    public boolean estEnCours() {
        return enCours;
    }
}
