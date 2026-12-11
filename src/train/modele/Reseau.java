package train.modele;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Modèle global du réseau ferroviaire : tronçons, cantons, trains, poste de circulation et horloge.
 * Les listes sont lues par les threads des trains pendant que l'interface les modifie :
 * ce sont donc des {@link CopyOnWriteArrayList}.
 */
public class Reseau {

    private final List<Troncon> troncons;
    private final List<Canton> cantons;
    private final List<Train> trains;
    private final PosteDeCirculation poste;
    private final Horloge horloge;
    private final Journal journal;

    public Reseau() {
        this.troncons = new CopyOnWriteArrayList<>();
        this.cantons = new CopyOnWriteArrayList<>();
        this.trains = new CopyOnWriteArrayList<>();
        this.poste = new PosteDeCirculation(this);
        this.horloge = new Horloge();
        this.journal = new Journal();
    }

    public PosteDeCirculation getPoste() {
        return poste;
    }

    public Horloge getHorloge() {
        return horloge;
    }

    public Journal getJournal() {
        return journal;
    }

    public void ajouterTroncon(Troncon troncon) {
        if (troncon != null && !troncons.contains(troncon)) {
            troncons.add(troncon);
        }
    }

    public void supprimerTroncon(Troncon troncon) {
        if (troncon == null) {
            return;
        }
        for (PointConnexion p : troncon.getPointsConnexion()) {
            Troncon voisin = p.getTronconConnecte();
            if (voisin != null) {
                for (PointConnexion pv : voisin.getPointsConnexion()) {
                    if (pv.getTronconConnecte() == troncon) {
                        pv.setTronconConnecte(null);
                    }
                }
                p.setTronconConnecte(null);
            }
        }
        troncons.remove(troncon);
        for (Train train : trains) {
            if (train.getTronconActuel() == troncon) {
                supprimerTrain(train);
            }
        }
    }

    public void vider() {
        for (Train train : trains) {
            train.arreter();
        }
        troncons.clear();
        cantons.clear();
        trains.clear();
    }

    public void ajouterCanton(Canton canton) {
        if (canton != null && !cantons.contains(canton)) {
            cantons.add(canton);
        }
    }

    /**
     * Découpe le réseau en cantons :
     * chaque voie unique (chaîne de tronçons entre deux aiguillages) forme un canton,
     * et chaque aiguillage forme son propre canton.
     */
    public void construireCantonsAutomatiques() {
        cantons.clear();
        for (Troncon t : troncons) {
            t.setCanton(null);
        }

        Set<Troncon> visites = new HashSet<>();
        int index = 1;

        for (Troncon depart : troncons) {
            if (visites.contains(depart)) {
                continue;
            }
            if (depart instanceof Aiguillage) {
                Canton canton = new Canton("X-" + depart.getId());
                canton.ajouterTroncon(depart);
                visites.add(depart);
                cantons.add(canton);
                continue;
            }
            Canton canton = new Canton("C" + (index++));
            Queue<Troncon> file = new ArrayDeque<>();
            file.add(depart);
            visites.add(depart);

            while (!file.isEmpty()) {
                Troncon courant = file.poll();
                canton.ajouterTroncon(courant);
                for (PointConnexion p : courant.getPointsConnexion()) {
                    Troncon voisin = p.getTronconConnecte();
                    if (voisin != null && !(voisin instanceof Aiguillage) && !visites.contains(voisin)) {
                        visites.add(voisin);
                        file.add(voisin);
                    }
                }
            }
            cantons.add(canton);
        }
    }

    public void ajouterTrain(Train train) {
        if (train != null && !trains.contains(train)) {
            trains.add(train);
        }
    }

    public void supprimerTrain(Train train) {
        if (train != null) {
            train.arreter();
            trains.remove(train);
        }
    }

    public PointConnexion trouverPointProche(double x, double y, double rayon) {
        PointConnexion meilleur = null;
        double meilleureDist = rayon;
        for (Troncon troncon : troncons) {
            for (PointConnexion point : troncon.getPointsConnexion()) {
                double dist = Math.hypot(point.getX() - x, point.getY() - y);
                if (dist <= meilleureDist) {
                    meilleureDist = dist;
                    meilleur = point;
                }
            }
        }
        return meilleur;
    }

    /**
     * Connecte automatiquement les points de connexion libres du tronçon donné
     * aux points proches d'autres tronçons du réseau.
     */
    public void connecterTroncon(Troncon nouveau, double rayon) {
        for (PointConnexion pNouveau : nouveau.getPointsConnexion()) {
            if (pNouveau.getTronconConnecte() != null) {
                continue;
            }
            for (Troncon autre : troncons) {
                if (autre == nouveau) {
                    continue;
                }
                for (PointConnexion pAutre : autre.getPointsConnexion()) {
                    if (pAutre.getTronconConnecte() == null
                            && pNouveau.estProcheDe(pAutre.getX(), pAutre.getY(), rayon)) {
                        pNouveau.setTronconConnecte(autre);
                        pAutre.setTronconConnecte(nouveau);
                        break;
                    }
                }
                if (pNouveau.getTronconConnecte() != null) {
                    break;
                }
            }
        }
    }

    public List<Troncon> getTroncons() {
        return Collections.unmodifiableList(troncons);
    }

    public List<Canton> getCantons() {
        return Collections.unmodifiableList(cantons);
    }

    public List<Train> getTrains() {
        return Collections.unmodifiableList(trains);
    }
}
