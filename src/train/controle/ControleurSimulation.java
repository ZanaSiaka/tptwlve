package train.controle;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.Timer;
import train.modele.Reseau;
import train.modele.Train;

/**
 * Contrôleur de la simulation : lance un thread par train, met l'horloge en marche ou en pause,
 * et rafraîchit l'affichage avec un {@code javax.swing.Timer} (les trains ne touchent jamais à Swing).
 */
public class ControleurSimulation {

    private final Reseau reseau;
    private final Timer timerAffichage;
    private final Map<Train, Thread> threadsTrains;
    private boolean enCours;

    public ControleurSimulation(Reseau reseau, Runnable onRafraichir) {
        this.reseau = reseau;
        this.enCours = false;
        this.threadsTrains = new LinkedHashMap<>();
        this.timerAffichage = new Timer(16, e -> {
            if (onRafraichir != null) {
                onRafraichir.run();
            }
        });
        this.timerAffichage.start();
    }

    public Reseau getReseau() {
        return reseau;
    }

    /** Démarre (ou reprend) la simulation. */
    public void demarrer() {
        if (enCours) {
            return;
        }
        reseau.construireCantonsAutomatiques();
        enCours = true;
        reseau.getHorloge().demarrer();
        reseau.getJournal().ajouter(reseau.getHorloge().maintenant(), "Simulation démarrée ("
                + reseau.getCantons().size() + " cantons, " + reseau.getTrains().size() + " trains)");
        for (Train train : reseau.getTrains()) {
            lancerTrain(train);
        }
    }

    /** Lance le thread d'un train ajouté pendant la simulation. */
    public void lancerTrain(Train train) {
        if (!enCours || threadsTrains.containsKey(train)) {
            return;
        }
        Thread thread = new Thread(train, "Train-" + train.getId());
        thread.setDaemon(true);
        threadsTrains.put(train, thread);
        thread.start();
    }

    /** Met la simulation en pause : les threads s'arrêtent et rendent leurs cantons. */
    public void arreter() {
        if (!enCours) {
            return;
        }
        enCours = false;
        for (Train train : threadsTrains.keySet()) {
            train.arreter();
        }
        for (Thread thread : threadsTrains.values()) {
            try {
                thread.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        threadsTrains.clear();
        reseau.getHorloge().pause();
        reseau.getJournal().ajouter(reseau.getHorloge().maintenant(), "Simulation en pause");
    }

    public void retirerTrain(Train train) {
        Thread thread = threadsTrains.remove(train);
        train.arreter();
        if (thread != null) {
            try {
                thread.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        reseau.supprimerTrain(train);
    }

    /** Arrête tout et remet l'horloge, les plans horaires et le journal à zéro. */
    public void reinitialiser() {
        arreter();
        reseau.getHorloge().reinitialiser();
        reseau.getJournal().vider();
        for (Train train : reseau.getTrains()) {
            train.getPlanHoraire().reinitialiser();
        }
    }

    public boolean estEnCours() {
        return enCours;
    }

    public double getFacteurTemps() {
        return reseau.getHorloge().getFacteur();
    }

    public void setFacteurTemps(double facteur) {
        reseau.getHorloge().setFacteur(facteur);
    }
}
