package train.modele;

import java.util.ArrayList;
import java.util.List;

/**
 * Train circulant sur le réseau dans son propre thread.
 * <p>
 * À chaque pas de temps, le train :
 * <ol>
 * <li>regarde la voie devant lui ({@link #PORTEE_ANTICIPATION}) ;</li>
 * <li>s'il approche d'un canton qu'il n'a pas encore réservé, demande l'itinéraire au poste de
 * circulation ; si un autre train l'occupe, il interroge ce train sur l'heure à laquelle il libérera
 * la voie et ralentit pour arriver juste après, sans s'arrêter (anticipation) ;</li>
 * <li>accélère ou freine vers sa vitesse cible et avance.</li>
 * </ol>
 * Le train ne modifie jamais l'interface : la vue lit son état, un {@code javax.swing.Timer} redessine.
 */
public class Train implements Runnable {

    /** États visibles du train (voir docs/etats-train.md). */
    public enum Etat {
        ARRETE("Arrêté"),
        EN_MARCHE("En marche"),
        RALENTI("Ralenti par anticipation"),
        ATTENTE_SIGNAL("Arrêté au signal"),
        A_QUAI("À quai"),
        EN_REPARATION("Au garage");

        private final String libelle;

        Etat(String libelle) {
            this.libelle = libelle;
        }

        public String getLibelle() {
            return libelle;
        }
    }

    /** Accélération et décélération, en px/s². */
    private static final double ACCELERATION = 70.0;
    private static final double DECELERATION = 140.0;
    /** Distance à laquelle le train regarde devant lui, en px. */
    public static final double PORTEE_ANTICIPATION = 320.0;
    /** Le train vise d'arriver un peu après la libération estimée, par prudence. */
    private static final double MARGE_TEMPS = 0.4;
    /** Vitesse résiduelle d'approche d'un point d'arrêt, en px/s. */
    private static final double VITESSE_APPROCHE = 6.0;

    private final String id;
    private final PlanHoraire planHoraire;
    private final Reseau reseau;
    private final Object lockEtat = new Object();

    // Position, protégée par lockEtat
    private Troncon tronconActuel;
    private PointConnexion pointEntree;
    private double avancement;

    // Utilisé uniquement par le thread du train
    private Troncon dernierArret;

    // Lus par l'interface et par les autres trains
    private volatile double vitesseEffective;
    private volatile Etat etat = Etat.ARRETE;
    private volatile Train trainGenant;
    private volatile Canton cantonConvoite;
    private volatile double finArret;
    private volatile double usure;
    private volatile double seuilUsure = Double.POSITIVE_INFINITY;
    private volatile boolean besoinReparation;
    private volatile double distanceParcourue;
    private volatile boolean enMarche;
    private volatile Thread thread;

    public Train(String id, double vitesse, Troncon tronconDepart, Reseau reseau) {
        this(id, PlanHoraire.omnibus(vitesse), tronconDepart, true, reseau);
    }

    public Train(String id, PlanHoraire planHoraire, Troncon tronconDepart, boolean sensDirect, Reseau reseau) {
        this.id = id;
        this.planHoraire = planHoraire;
        this.reseau = reseau;
        this.tronconActuel = tronconDepart;
        this.avancement = 0.0;
        if (tronconDepart != null && !tronconDepart.getPointsConnexion().isEmpty()) {
            List<PointConnexion> pts = tronconDepart.getPointsConnexion();
            this.pointEntree = (!sensDirect && pts.size() >= 2) ? pts.get(1) : pts.get(0);
        }
    }

    // ------------------------------------------------------------------
    // Accesseurs
    // ------------------------------------------------------------------

    public String getId() {
        return id;
    }

    public double getVitesse() {
        return planHoraire.getVitesseNominale();
    }

    public void setVitesse(double vitesse) {
        planHoraire.setVitesseNominale(vitesse);
    }

    public double getVitesseEffective() {
        return vitesseEffective;
    }

    public PlanHoraire getPlanHoraire() {
        return planHoraire;
    }

    public Reseau getReseau() {
        return reseau;
    }

    public Etat getEtat() {
        return etat;
    }

    public boolean estEnAttenteCanton() {
        return etat == Etat.ATTENTE_SIGNAL;
    }

    public boolean estEnRalentissementAnticipe() {
        return etat == Etat.RALENTI;
    }

    public boolean estEnMarche() {
        return enMarche;
    }

    /** Train qui gêne celui-ci (cause du ralentissement ou de l'attente), ou null. */
    public Train getTrainGenant() {
        return trainGenant;
    }

    /** Canton que ce train attend, ou null. */
    public Canton getCantonConvoite() {
        return cantonConvoite;
    }

    /** Heure (temps de simulation) de fin de l'arrêt en gare ou au garage. */
    public double getFinArret() {
        return finArret;
    }

    public double getUsure() {
        return usure;
    }

    public double getSeuilUsure() {
        return seuilUsure;
    }

    /** Distance au-delà de laquelle le train doit passer au garage de réparation. */
    public void setSeuilUsure(double seuilUsure) {
        this.seuilUsure = seuilUsure;
    }

    public boolean estBesoinReparation() {
        return besoinReparation;
    }

    /** Demande au train de passer au prochain garage. */
    public void envoyerAuGarage() {
        if (!besoinReparation) {
            besoinReparation = true;
            journaliser("est envoyé au garage");
        }
    }

    public double getDistanceParcourue() {
        return distanceParcourue;
    }

    public Troncon getTronconActuel() {
        synchronized (lockEtat) {
            return tronconActuel;
        }
    }

    public double getAvancement() {
        synchronized (lockEtat) {
            return avancement;
        }
    }

    /** Coordonnées {x, y, angle} actuelles du train, pour l'affichage. Ne bloque jamais. */
    public double[] getCoordonnees() {
        synchronized (lockEtat) {
            if (tronconActuel == null || pointEntree == null) {
                return new double[] { 0, 0, 0 };
            }
            PointConnexion sortie = tronconActuel.getPointSortie(pointEntree);
            if (sortie == null) {
                for (PointConnexion p : tronconActuel.getPointsConnexion()) {
                    if (p != pointEntree) {
                        sortie = p;
                        break;
                    }
                }
            }
            return tronconActuel.getCoordonnees(avancement, pointEntree, sortie);
        }
    }

    // ------------------------------------------------------------------
    // Cycle de vie
    // ------------------------------------------------------------------

    public void demarrer() {
        enMarche = true;
    }

    /** Arrête le train : son thread se termine et libère ses cantons. */
    public void arreter() {
        enMarche = false;
        Thread t = thread;
        if (t != null) {
            t.interrupt();
        }
    }

    @Override
    public void run() {
        thread = Thread.currentThread();
        enMarche = true;
        PosteDeCirculation poste = reseau.getPoste();
        Horloge horloge = reseau.getHorloge();
        try {
            Troncon depart = getTronconActuel();
            if (depart != null && depart.getCanton() != null && depart.getCanton().getOccupant() != this) {
                if (!depart.getCanton().estLibre()) {
                    trainGenant = depart.getCanton().getOccupant();
                    cantonConvoite = depart.getCanton();
                    changerEtat(Etat.ATTENTE_SIGNAL, "attend que " + depart.getCanton() + " se libère pour partir");
                }
                poste.reserverCanton(this, depart.getCanton());
                trainGenant = null;
                cantonConvoite = null;
            }
            changerEtat(Etat.EN_MARCHE, null);

            double tPrecedent = horloge.maintenant();
            while (enMarche) {
                Thread.sleep(15);
                double t = horloge.maintenant();
                double dt = Math.min(0.1, t - tPrecedent);
                tPrecedent = t;
                if (dt > 0) {
                    avancer(dt);
                }
            }
        } catch (InterruptedException e) {
            // Arrêt demandé : on sort proprement.
        } finally {
            enMarche = false;
            vitesseEffective = 0.0;
            etat = Etat.ARRETE;
            trainGenant = null;
            cantonConvoite = null;
            poste.libererTout(this);
            thread = null;
        }
    }

    // ------------------------------------------------------------------
    // Déplacement
    // ------------------------------------------------------------------

    /** Fait avancer le train pendant {@code dt} secondes de simulation. */
    public void avancer(double dt) throws InterruptedException {
        double cible = calculerVitesseCible();
        double v = vitesseEffective;
        v = (v < cible) ? Math.min(cible, v + ACCELERATION * dt) : Math.max(cible, v - DECELERATION * dt);
        vitesseEffective = v;

        double reste = v * dt;
        for (int garde = 0; reste > 1e-9 && garde < 20; garde++) {
            Troncon courant;
            PointConnexion sortie;
            boolean arretIci = false;
            synchronized (lockEtat) {
                courant = tronconActuel;
                if (courant == null || pointEntree == null) {
                    return;
                }
                sortie = courant.getPointSortie(pointEntree);
                if (sortie == null) {
                    return;
                }
                double longueur = courant.getLongueur();
                double limite = longueur;
                if (doitMarquerArret(courant) && avancement < longueur / 2) {
                    limite = longueur / 2;
                    arretIci = true;
                }
                double disponible = limite - avancement;
                if (reste < disponible) {
                    avancement += reste;
                    compterDistance(reste);
                    return;
                }
                avancement = limite;
                compterDistance(disponible);
                reste -= disponible;
            }
            if (arretIci) {
                marquerArret(courant);
                return;
            }
            if (!franchirFinTroncon(courant, sortie)) {
                return;
            }
        }
    }

    private void compterDistance(double d) {
        distanceParcourue += d;
        usure += d;
        if (usure > seuilUsure && !besoinReparation) {
            besoinReparation = true;
            journaliser("doit passer au garage (usure)");
        }
    }

    /** Passage au tronçon suivant, avec réservation de l'itinéraire si nécessaire. */
    private boolean franchirFinTroncon(Troncon courant, PointConnexion sortie) throws InterruptedException {
        PosteDeCirculation poste = reseau.getPoste();
        Troncon suivant = sortie.getTronconConnecte();
        PointConnexion nouvelleEntree = (suivant == null) ? null : suivant.trouverPointConnexionPour(courant, sortie);
        if (nouvelleEntree == null) {
            faireDemiTour(sortie);
            return false;
        }

        Canton cantonActuel = courant.getCanton();
        Canton cantonSuivant = suivant.getCanton();

        if (cantonSuivant != null && cantonSuivant.getOccupant() != this) {
            List<Itineraire> options = choisirOptions(poste.itinerairesDepuis(courant, sortie));
            if (options.isEmpty()) {
                faireDemiTour(sortie);
                return false;
            }
            if (poste.essayerReserver(this, options) == null) {
                vitesseEffective = 0.0;
                Conflit conflit = evaluerConflit(options);
                trainGenant = conflit.train;
                cantonConvoite = conflit.canton;
                changerEtat(Etat.ATTENTE_SIGNAL, "s'arrête au signal : " + conflit.canton + " occupé par " + nom(conflit.train));
                poste.reserverPremierDisponible(this, options);
                trainGenant = null;
                cantonConvoite = null;
                changerEtat(Etat.EN_MARCHE, null);
            }
        }

        if (suivant.getPointSortie(nouvelleEntree) == null) {
            // Aiguillage en impasse : on rend ce qu'on vient de réserver et on repart en arrière.
            if (cantonSuivant != cantonActuel) {
                poste.liberer(this, cantonSuivant);
            }
            faireDemiTour(sortie);
            return false;
        }

        synchronized (lockEtat) {
            tronconActuel = suivant;
            pointEntree = nouvelleEntree;
            avancement = 0.0;
        }
        dernierArret = null;
        if (cantonActuel != null && cantonActuel != cantonSuivant) {
            poste.liberer(this, cantonActuel);
        }
        return true;
    }

    private void faireDemiTour(PointConnexion nouveauDepart) {
        synchronized (lockEtat) {
            pointEntree = nouveauDepart;
            avancement = 0.0;
        }
        vitesseEffective = 0.0;
        journaliser("fait demi-tour en bout de voie");
    }

    /** Filtre et ordonne les itinéraires selon le plan horaire et l'état du train. */
    private List<Itineraire> choisirOptions(List<Itineraire> options) {
        if (options.isEmpty()) {
            return options;
        }
        if (besoinReparation) {
            List<Itineraire> versGarage = new ArrayList<>();
            for (Itineraire it : options) {
                if (it.contientGarage()) {
                    versGarage.add(it);
                }
            }
            if (!versGarage.isEmpty()) {
                return versGarage;
            }
        }
        PlanHoraire.Arret prochain = planHoraire.getProchainArret();
        if (prochain != null) {
            List<Itineraire> versGare = new ArrayList<>();
            for (Itineraire it : options) {
                if (it.getGare() != null && it.getGare().getNom().equals(prochain.getGare())) {
                    versGare.add(it);
                }
            }
            if (!versGare.isEmpty()) {
                return versGare;
            }
        }
        boolean prefereGares = !planHoraire.estDirect() && !planHoraire.estCadence();
        List<Itineraire> preferes = new ArrayList<>();
        List<Itineraire> autres = new ArrayList<>();
        List<Itineraire> garages = new ArrayList<>();
        for (Itineraire it : options) {
            if (it.contientGarage()) {
                garages.add(it);
            } else if ((it.getGare() != null) == prefereGares) {
                preferes.add(it);
            } else {
                autres.add(it);
            }
        }
        preferes.addAll(autres);
        preferes.addAll(garages);
        return preferes;
    }

    private boolean doitMarquerArret(Troncon t) {
        if (t == dernierArret) {
            return false;
        }
        if (t instanceof Gare) {
            return planHoraire.doitSArreter((Gare) t);
        }
        if (t instanceof Garage) {
            return besoinReparation;
        }
        return false;
    }

    /** Arrêt en gare (selon le plan horaire) ou au garage (réparation). */
    private void marquerArret(Troncon t) throws InterruptedException {
        Horloge horloge = reseau.getHorloge();
        double arrivee = horloge.maintenant();
        vitesseEffective = 0.0;
        dernierArret = t;
        finRalentissement();
        if (t instanceof Gare) {
            Gare gare = (Gare) t;
            finArret = planHoraire.calculerDepart(gare, arrivee);
            changerEtat(Etat.A_QUAI, "arrive à quai en " + gare.getNom());
            attendreJusqua(finArret);
            planHoraire.validerDepart(horloge.maintenant());
            double ecart = planHoraire.getDernierEcart();
            if (planHoraire.estCadence() && ecart > 0.5) {
                journaliser(String.format("part de %s avec %.1f s de retard", gare.getNom(), ecart));
            } else if (planHoraire.estCadence()) {
                journaliser("part de " + gare.getNom() + " à l'heure");
            }
        } else if (t instanceof Garage) {
            Garage garage = (Garage) t;
            finArret = arrivee + garage.getDureeReparationMs() / 1000.0;
            changerEtat(Etat.EN_REPARATION, "entre au garage pour révision");
            attendreJusqua(finArret);
            usure = 0.0;
            besoinReparation = false;
            journaliser("sort du garage, révisé");
        }
        changerEtat(Etat.EN_MARCHE, null);
    }

    private void attendreJusqua(double instant) throws InterruptedException {
        Horloge horloge = reseau.getHorloge();
        while (enMarche && horloge.maintenant() < instant) {
            Thread.sleep(15);
        }
    }

    // ------------------------------------------------------------------
    // Anticipation
    // ------------------------------------------------------------------

    private enum TypeApproche { SIGNAL, ARRET, FIN_DE_VOIE }

    /** Ce que le train voit devant lui : un signal (canton non réservé), un arrêt ou une fin de voie. */
    private static final class Approche {
        final TypeApproche type;
        final double distance;
        final Troncon troncon;
        final PointConnexion sortie;

        Approche(TypeApproche type, double distance, Troncon troncon, PointConnexion sortie) {
            this.type = type;
            this.distance = distance;
            this.troncon = troncon;
            this.sortie = sortie;
        }
    }

    private static final class Conflit {
        final double temps;
        final Train train;
        final Canton canton;

        Conflit(double temps, Train train, Canton canton) {
            this.temps = temps;
            this.train = train;
            this.canton = canton;
        }
    }

    private Approche calculerApproche() {
        Troncon t;
        PointConnexion e;
        double av;
        synchronized (lockEtat) {
            t = tronconActuel;
            e = pointEntree;
            av = avancement;
        }
        if (t == null || e == null) {
            return null;
        }
        PointConnexion s = t.getPointSortie(e);
        if (s == null) {
            return null;
        }
        if (doitMarquerArret(t) && av < t.getLongueur() / 2) {
            return new Approche(TypeApproche.ARRET, t.getLongueur() / 2 - av, t, s);
        }
        double d = t.getLongueur() - av;
        for (int i = 0; i < 40 && d <= PORTEE_ANTICIPATION; i++) {
            Troncon n = s.getTronconConnecte();
            PointConnexion en = (n == null) ? null : n.trouverPointConnexionPour(t, s);
            if (en == null) {
                return new Approche(TypeApproche.FIN_DE_VOIE, d, t, s);
            }
            Canton cn = n.getCanton();
            if (cn != null && cn.getOccupant() != this) {
                return new Approche(TypeApproche.SIGNAL, d, t, s);
            }
            PointConnexion sn = n.getPointSortie(en);
            if (sn == null) {
                return new Approche(TypeApproche.FIN_DE_VOIE, d, t, s);
            }
            if (doitMarquerArret(n)) {
                return new Approche(TypeApproche.ARRET, d + n.getLongueur() / 2, n, sn);
            }
            d += n.getLongueur();
            t = n;
            s = sn;
        }
        return null;
    }

    /**
     * Vitesse visée : nominale si la voie est libre (l'itinéraire est alors réservé à l'avance),
     * réduite si un autre train occupe la suite, freinage si un arrêt approche.
     */
    private double calculerVitesseCible() {
        double vNominale = planHoraire.getVitesseNominale();
        Approche approche = calculerApproche();
        if (approche == null) {
            finRalentissement();
            return vNominale;
        }
        if (approche.type != TypeApproche.SIGNAL) {
            finRalentissement();
            return Math.min(vNominale, vitesseFreinage(approche.distance));
        }

        PosteDeCirculation poste = reseau.getPoste();
        List<Itineraire> options = choisirOptions(poste.itinerairesDepuis(approche.troncon, approche.sortie));
        if (options.isEmpty()) {
            return Math.min(vNominale, vitesseFreinage(approche.distance));
        }
        if (poste.essayerReserver(this, options) != null) {
            // Voie libre : itinéraire réservé à l'avance, on continue à pleine vitesse.
            finRalentissement();
            return vNominale;
        }

        // Conflit : on demande aux trains occupants quand ils libéreront la voie.
        Conflit conflit = evaluerConflit(options);
        trainGenant = conflit.train;
        cantonConvoite = conflit.canton;
        double v = planHoraire.calculerVitesseAnticipee(approche.distance, conflit.temps + MARGE_TEMPS);
        v = Math.min(v, vitesseFreinage(approche.distance));
        if (etat == Etat.EN_MARCHE) {
            changerEtat(Etat.RALENTI, "ralentit par anticipation : " + conflit.canton + " occupé par " + nom(conflit.train));
        }
        return v;
    }

    private double vitesseFreinage(double distance) {
        return Math.sqrt(2.0 * DECELERATION * Math.max(0.0, distance)) + VITESSE_APPROCHE;
    }

    private void finRalentissement() {
        trainGenant = null;
        cantonConvoite = null;
        if (etat == Etat.RALENTI) {
            changerEtat(Etat.EN_MARCHE, null);
        }
    }

    /** Itinéraire qui se libérera le plus tôt, d'après les estimations des trains occupants. */
    private Conflit evaluerConflit(List<Itineraire> options) {
        double meilleurTemps = Double.POSITIVE_INFINITY;
        Train meilleurGene = null;
        Canton meilleurCanton = null;
        for (Itineraire it : options) {
            double temps = 0.0;
            Train gene = null;
            Canton canton = null;
            for (Canton c : it.getCantons()) {
                Train occupant = c.getOccupant();
                if (occupant != null && occupant != this) {
                    double t = occupant.estimerTempsLiberation(c);
                    if (gene == null || t > temps) {
                        temps = t;
                        gene = occupant;
                        canton = c;
                    }
                }
            }
            if (temps < meilleurTemps) {
                meilleurTemps = temps;
                meilleurGene = gene;
                meilleurCanton = canton;
            }
        }
        return new Conflit(Double.isInfinite(meilleurTemps) ? 0.0 : meilleurTemps, meilleurGene, meilleurCanton);
    }

    /**
     * Communication entre trains : estime dans combien de secondes ce train aura quitté {@code canton}.
     * Tient compte de sa vitesse, de la distance qu'il lui reste et d'un éventuel arrêt en cours.
     */
    public double estimerTempsLiberation(Canton canton) {
        Troncon t;
        PointConnexion e;
        double av;
        synchronized (lockEtat) {
            t = tronconActuel;
            e = pointEntree;
            av = avancement;
        }
        if (t == null || e == null) {
            return 5.0;
        }
        double v = Math.max(vitesseEffective, planHoraire.getVitesseMinimale());
        double attente = 0.0;
        Etat etatCourant = etat;
        if (etatCourant == Etat.A_QUAI || etatCourant == Etat.EN_REPARATION) {
            attente = Math.max(0.0, finArret - reseau.getHorloge().maintenant());
            v = Math.max(v, planHoraire.getVitesseNominale() * 0.5);
        } else if (etatCourant == Etat.ATTENTE_SIGNAL || etatCourant == Etat.ARRETE) {
            attente = 3.0;
        }

        boolean dedans = (t.getCanton() == canton);
        PointConnexion s = t.getPointSortie(e);
        double d = t.getLongueur() - av;
        for (int i = 0; s != null && i < 60 && d < 5000; i++) {
            Troncon n = s.getTronconConnecte();
            PointConnexion en = (n == null) ? null : n.trouverPointConnexionPour(t, s);
            if (en == null) {
                break;
            }
            boolean nDedans = (n.getCanton() == canton);
            if (dedans && !nDedans) {
                break;
            }
            dedans = dedans || nDedans;
            d += n.getLongueur();
            t = n;
            s = n.getPointSortie(en);
        }
        return attente + d / v;
    }

    // ------------------------------------------------------------------
    // Journal
    // ------------------------------------------------------------------

    private void changerEtat(Etat nouveau, String message) {
        if (etat != nouveau) {
            etat = nouveau;
            if (message != null) {
                journaliser(message);
            }
        }
    }

    private void journaliser(String message) {
        reseau.getJournal().ajouter(reseau.getHorloge().maintenant(), id + " " + message);
    }

    private static String nom(Train train) {
        return (train == null) ? "?" : train.getId();
    }

    @Override
    public String toString() {
        return id;
    }
}
