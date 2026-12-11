package train.modele;

/**
 * Représente un train circulant sur le réseau dans son propre thread.
 */
public class Train implements Runnable {

    private final String id;
    private final PlanHoraire planHoraire;
    private double vitesse;
    private volatile double vitesseEffective;
    private Troncon tronconActuel;
    private PointConnexion pointEntree;
    private double avancement;
    private volatile boolean enMarche;
    private volatile boolean enAttenteCanton;
    private volatile boolean enRalentissementAnticipe;
    private final Reseau reseau;
    private final Object lockEtat = new Object();

    public Train(String id, double vitesse, Troncon tronconDepart, Reseau reseau) {
        this.id = id;
        this.planHoraire = new PlanHoraire(vitesse);
        this.vitesse = vitesse;
        this.vitesseEffective = vitesse;
        this.tronconActuel = tronconDepart;
        this.pointEntree = (tronconDepart != null && !tronconDepart.getPointsConnexion().isEmpty())
                ? tronconDepart.getPointsConnexion().get(0)
                : null;
        this.avancement = 0.0;
        this.enMarche = false;
        this.enAttenteCanton = false;
        this.enRalentissementAnticipe = false;
        this.reseau = reseau;
    }

    public String getId() {
        return id;
    }

    public double getVitesse() {
        return vitesse;
    }

    public double getVitesseEffective() {
        return vitesseEffective;
    }

    public PlanHoraire getPlanHoraire() {
        return planHoraire;
    }

    public boolean estEnRalentissementAnticipe() {
        return enRalentissementAnticipe;
    }

    public void setVitesse(double vitesse) {
        this.vitesse = vitesse;
        this.planHoraire.setVitesseNominale(vitesse);
    }

    public double getDistanceRestanteTroncon() {
        synchronized (lockEtat) {
            if (tronconActuel == null) {
                return 0.0;
            }
            return Math.max(0.0, tronconActuel.getLongueur() - avancement);
        }
    }

    public double getTempsLiberationEstime() {
        return getDistanceRestanteTroncon() / Math.max(1.0, vitesseEffective);
    }

    public boolean estEnAttenteCanton() {
        return enAttenteCanton;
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

    public Reseau getReseau() {
        return reseau;
    }

    /**
     * Retourne les coordonnées {x, y, angle} actuelles du train pour l'affichage.
     * Ne bloque jamais sur la réservation d'un canton.
     */
    public double[] getCoordonnees() {
        synchronized (lockEtat) {
            if (tronconActuel == null || pointEntree == null) {
                return new double[] { 0, 0, 0 };
            }
            PointConnexion sortie = tronconActuel.getPointSortie(pointEntree);
            if (sortie == null && !tronconActuel.getPointsConnexion().isEmpty()) {
                sortie = tronconActuel.getPointsConnexion().get(0);
            }
            return tronconActuel.getCoordonnees(avancement, pointEntree, sortie);
        }
    }

    public void demarrer() {
        enMarche = true;
    }

    public void arreter() {
        enMarche = false;
    }

    /**
     * Évalue les conflits potentiels en aval (canton occupé ou train plus lent)
     * et ajuste vitesseEffective par anticipation pour éviter l'arrêt complet.
     */
    public void evaluerAnticipation() {
        Troncon courant;
        PointConnexion pointSortie;
        double distRestante;

        synchronized (lockEtat) {
            if (tronconActuel == null || pointEntree == null) {
                vitesseEffective = planHoraire.getVitesseNominale();
                enRalentissementAnticipe = false;
                return;
            }
            courant = tronconActuel;
            pointSortie = courant.getPointSortie(pointEntree);
            distRestante = Math.max(0.0, courant.getLongueur() - avancement);
        }

        if (pointSortie == null) {
            vitesseEffective = planHoraire.getVitesseMinimale();
            enRalentissementAnticipe = true;
            return;
        }

        Troncon suivant = pointSortie.getTronconConnecte();
        if (suivant != null) {
            Canton cantonActuel = courant.getCanton();
            Canton cantonSuivant = suivant.getCanton();
            if (cantonSuivant != null && cantonSuivant != cantonActuel) {
                Train occupant = cantonSuivant.getOccupant();
                if (occupant != null && occupant != this) {
                    double tempsLib = occupant.getTempsLiberationEstime();
                    vitesseEffective = planHoraire.calculerVitesseAnticipee(distRestante, tempsLib);
                    enRalentissementAnticipe = true;
                    return;
                }
            }

            if (reseau != null) {
                for (Train autre : reseau.getTrains()) {
                    if (autre != this && autre.getTronconActuel() == suivant
                            && autre.getVitesseEffective() < planHoraire.getVitesseNominale()) {
                        vitesseEffective = Math.max(planHoraire.getVitesseMinimale(),
                                Math.min(planHoraire.getVitesseNominale(), autre.getVitesseEffective() * 0.9));
                        enRalentissementAnticipe = true;
                        return;
                    }
                }
            }
        }

        vitesseEffective = planHoraire.getVitesseNominale();
        enRalentissementAnticipe = false;
    }

    public void avancer(double dt) throws InterruptedException {
        evaluerAnticipation();
        Troncon courant;
        PointConnexion entree;
        PointConnexion pointSortie;
        double nouvelAvancement;
        double longueur;

        synchronized (lockEtat) {
            if (tronconActuel == null || pointEntree == null) {
                return;
            }
            pointSortie = tronconActuel.getPointSortie(pointEntree);
            if (pointSortie == null) {
                return;
            }
            courant = tronconActuel;
            entree = pointEntree;
            longueur = courant.getLongueur();
            avancement += vitesseEffective * dt;
            if (avancement < longueur) {
                return;
            }
            nouvelAvancement = avancement;
        }

        while (nouvelAvancement >= longueur) {
            double surplus = nouvelAvancement - longueur;
            Troncon suivant = pointSortie.getTronconConnecte();
            if (suivant == null) {
                synchronized (lockEtat) {
                    inverserSens(pointSortie);
                    avancement = Math.min(surplus, tronconActuel.getLongueur());
                }
                return;
            }

            PointConnexion nouvelleEntree = suivant.trouverPointConnexionPour(courant, pointSortie);
            if (nouvelleEntree == null) {
                synchronized (lockEtat) {
                    inverserSens(pointSortie);
                }
                return;
            }

            if (suivant instanceof Aiguillage) {
                ((Aiguillage) suivant).basculerSiAutomatique(nouvelleEntree);
            }

            PointConnexion nouvelleSortie = suivant.getPointSortie(nouvelleEntree);
            if (nouvelleSortie == null) {
                synchronized (lockEtat) {
                    avancement = longueur;
                }
                return;
            }

            Canton cantonActuel = courant.getCanton();
            Canton cantonSuivant = suivant.getCanton();

            // Réservation du canton suivant AVANT d'y entrer (hors lockEtat)
            if (cantonSuivant != null && cantonSuivant != cantonActuel) {
                synchronized (lockEtat) {
                    avancement = longueur;
                }
                enAttenteCanton = true;
                try {
                    cantonSuivant.reserver(this);
                } finally {
                    enAttenteCanton = false;
                }
            }

            synchronized (lockEtat) {
                tronconActuel = suivant;
                pointEntree = nouvelleEntree;
                avancement = surplus;
                courant = suivant;
                entree = nouvelleEntree;
                pointSortie = nouvelleSortie;
                longueur = courant.getLongueur();
                nouvelAvancement = avancement;
            }

            // Libération du canton précédent après en être sorti
            if (cantonActuel != null && cantonActuel != cantonSuivant) {
                cantonActuel.liberer(this);
            }

            // Arrêt en gare ou maintenance au garage
            if (suivant instanceof Gare) {
                int pause = ((Gare) suivant).getDureeArretMs();
                if (pause > 0) {
                    Thread.sleep(pause);
                }
            } else if (suivant instanceof Garage) {
                int pause = ((Garage) suivant).getDureeReparationMs();
                if (pause > 0) {
                    Thread.sleep(pause);
                }
            }
        }
    }

    private void inverserSens(PointConnexion nouveauDepart) {
        this.pointEntree = nouveauDepart;
        this.avancement = 0.0;
    }

    @Override
    public void run() {
        enMarche = true;
        try {
            Troncon depart = getTronconActuel();
            if (depart != null && depart.getCanton() != null) {
                enAttenteCanton = true;
                depart.getCanton().reserver(this);
                enAttenteCanton = false;
            }
            while (enMarche) {
                avancer(0.02);
                Thread.sleep(20);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            enMarche = false;
            enAttenteCanton = false;
            Troncon courant = getTronconActuel();
            if (courant != null && courant.getCanton() != null) {
                courant.getCanton().liberer(this);
            }
        }
    }
}
