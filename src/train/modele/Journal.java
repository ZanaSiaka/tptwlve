package train.modele;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;

/**
 * Journal des événements de circulation (attentes, ralentissements, arrêts en gare...).
 * Écrit par les threads des trains, lu par l'interface : toutes les méthodes sont synchronisées.
 */
public class Journal {

    private static final int TAILLE_MAX = 80;

    private final Deque<String> lignes = new ArrayDeque<>();
    private String dernierMessage = "";

    public synchronized void ajouter(double temps, String message) {
        if (message.equals(dernierMessage)) {
            return;
        }
        dernierMessage = message;
        lignes.addFirst(String.format("%6.1f s  %s", temps, message));
        while (lignes.size() > TAILLE_MAX) {
            lignes.removeLast();
        }
    }

    /** Les {@code n} événements les plus récents, du plus récent au plus ancien. */
    public synchronized List<String> dernieres(int n) {
        List<String> resultat = new ArrayList<>();
        Iterator<String> it = lignes.iterator();
        while (it.hasNext() && resultat.size() < n) {
            resultat.add(it.next());
        }
        return resultat;
    }

    public synchronized void vider() {
        lignes.clear();
        dernierMessage = "";
    }
}
