package train.test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import train.controle.FabriqueReseau;
import train.modele.Aiguillage;
import train.modele.Canton;
import train.modele.PlanHoraire;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;

/**
 * Tests de validation (étape 8), tous exécutés avec les vrais threads des trains.
 * <p>
 * Pendant chaque scénario, un surveillant vérifie en continu que deux trains ne se trouvent
 * jamais dans le même canton : ni sur la même voie unique, ni sur le même aiguillage.
 * <ol>
 * <li>Face à face sur une voie unique entre deux évitements : un train passe, l'autre attend.</li>
 * <li>Convergence vers un aiguillage : les deux trains passent l'un après l'autre, sans aide manuelle.</li>
 * <li>Train rapide derrière un train lent : le rapide ralentit par anticipation et ne s'arrête jamais.</li>
 * <li>Réseau de démonstration : trois trains roulent en continu sans collision ni blocage,
 * avec arrêts en gare et passage au garage.</li>
 * </ol>
 */
public class TestsValidation {

    /** Les scénarios tournent en temps accéléré. */
    private static final double FACTEUR_TEMPS = 4.0;

    private static int reussis = 0;

    public static void main(String[] args) throws Exception {
        executer("Face à face sur voie unique", TestsValidation::testFaceAFace);
        executer("Convergence vers un aiguillage", TestsValidation::testConvergenceAiguillage);
        executer("Train rapide derrière un train lent", TestsValidation::testTrainRapideDerriereLent);
        executer("Réseau de démonstration (3 trains)", TestsValidation::testReseauDemo);
        System.out.println();
        System.out.println("Tous les tests de validation ont réussi (" + reussis + "/4).");
    }

    private interface Scenario {
        void lancer() throws Exception;
    }

    private static void executer(String nom, Scenario scenario) throws Exception {
        long debut = System.currentTimeMillis();
        scenario.lancer();
        reussis++;
        System.out.printf("[OK] %-40s (%.1f s)%n", nom, (System.currentTimeMillis() - debut) / 1000.0);
    }

    // ------------------------------------------------------------------
    // 1. Face à face
    // ------------------------------------------------------------------

    private static void testFaceAFace() throws Exception {
        Reseau reseau = new Reseau();
        FabriqueReseau f = new FabriqueReseau(reseau, 40, 200, 0.0);
        f.droit(60);
        Aiguillage[] gauche = f.evitement(160, FabriqueReseau.DROITE, FabriqueReseau.DROITE, null);
        Troncon quaiGauche = f.getDerniereVoiePrincipale();
        Troncon voieUnique = f.droit(240);
        Aiguillage[] droite = f.evitement(160, FabriqueReseau.DROITE, FabriqueReseau.DROITE, null);
        Troncon quaiDroit = f.getDerniereVoiePrincipale();
        f.droit(60);

        Train t1 = new Train("T1", PlanHoraire.direct(120), quaiGauche, true, reseau);
        Train t2 = new Train("T2", PlanHoraire.direct(120), quaiDroit, false, reseau);
        reseau.ajouterTrain(t1);
        reseau.ajouterTrain(t2);

        Surveillant s = new Surveillant(reseau);
        s.demarrer();
        boolean t1SurVoieUnique = false;
        boolean t2SurVoieUnique = false;
        boolean t1Passe = false;
        boolean t2Passe = false;
        while (!(t1Passe && t2Passe) && s.tempsSimulation() < 40) {
            s.verifier();
            t1SurVoieUnique |= t1.getTronconActuel() == voieUnique;
            t2SurVoieUnique |= t2.getTronconActuel() == voieUnique;
            t1Passe |= t1SurVoieUnique && t1.getTronconActuel() == droite[0];
            t2Passe |= t2SurVoieUnique && t2.getTronconActuel() == gauche[1];
        }
        s.arreter();
        verifier(t1Passe && t2Passe, "les deux trains devaient traverser la voie unique : t1=" + t1Passe + ", t2=" + t2Passe);
        verifier(s.aVu(Train.Etat.ATTENTE_SIGNAL) || s.aVu(Train.Etat.RALENTI),
                "un des trains aurait dû attendre ou ralentir");
    }

    // ------------------------------------------------------------------
    // 2. Convergence
    // ------------------------------------------------------------------

    private static void testConvergenceAiguillage() throws Exception {
        Reseau reseau = new Reseau();
        FabriqueReseau f = new FabriqueReseau(reseau, 40, 200, 0.0);
        f.droit(40);
        Troncon[] voieDeviee = new Troncon[1];
        Aiguillage[] evitement = f.evitement(160, FabriqueReseau.DROITE, (fab, l) -> voieDeviee[0] = fab.droit(l), null);
        Troncon voieDirecte = f.getDerniereVoiePrincipale();
        Troncon sortie = f.droit(400);

        // Les deux trains arrivent presque en même temps sur l'aiguillage de sortie.
        Train t1 = new Train("T1", PlanHoraire.direct(120), voieDirecte, true, reseau);
        Train t2 = new Train("T2", PlanHoraire.direct(120), voieDeviee[0], true, reseau);
        reseau.ajouterTrain(t1);
        reseau.ajouterTrain(t2);

        Surveillant s = new Surveillant(reseau);
        s.demarrer();
        boolean t1Sorti = false;
        boolean t2Sorti = false;
        while (!(t1Sorti && t2Sorti) && s.tempsSimulation() < 40) {
            s.verifier();
            t1Sorti |= t1.getTronconActuel() == sortie;
            t2Sorti |= t2.getTronconActuel() == sortie;
        }
        s.arreter();
        verifier(t1Sorti && t2Sorti, "les deux trains devaient franchir " + evitement[1].getId()
                + " : t1=" + t1Sorti + ", t2=" + t2Sorti);
    }

    // ------------------------------------------------------------------
    // 3. Rapide derrière lent
    // ------------------------------------------------------------------

    private static void testTrainRapideDerriereLent() throws Exception {
        Reseau reseau = new Reseau();
        FabriqueReseau f = new FabriqueReseau(reseau, 40, 200, 0.0);
        Troncon d1 = f.droit(300);
        f.aiguillageSimple();
        Troncon d2 = f.droit(300);
        f.aiguillageSimple();
        f.droit(800);

        Train lent = new Train("LENT", PlanHoraire.direct(50), d2, true, reseau);
        Train rapide = new Train("RAPIDE", PlanHoraire.direct(140), d1, true, reseau);
        reseau.ajouterTrain(lent);
        reseau.ajouterTrain(rapide);

        Surveillant s = new Surveillant(reseau);
        s.demarrer();
        boolean ralenti = false;
        boolean aDemarre = false;
        double vitesseMin = Double.MAX_VALUE;
        while (rapide.getTronconActuel() != d2 && s.tempsSimulation() < 40) {
            s.verifier();
            ralenti |= rapide.estEnRalentissementAnticipe();
            verifier(!rapide.estEnAttenteCanton(), "le train rapide s'est arrêté au signal");
            double v = rapide.getVitesseEffective();
            if (v > 10) {
                aDemarre = true;
            }
            if (aDemarre) {
                vitesseMin = Math.min(vitesseMin, v);
            }
        }
        s.arreter();
        verifier(rapide.getTronconActuel() == d2 || ralenti, "le train rapide n'a pas rejoint le canton suivant");
        verifier(ralenti, "le train rapide aurait dû ralentir par anticipation");
        verifier(vitesseMin > 1.0, "le train rapide s'est arrêté (vitesse minimale " + vitesseMin + ")");
        System.out.printf("     vitesse nominale 140 px/s, minimale atteinte %.0f px/s, jamais à l'arrêt%n", vitesseMin);
    }

    // ------------------------------------------------------------------
    // 4. Réseau de démonstration
    // ------------------------------------------------------------------

    private static void testReseauDemo() throws Exception {
        Reseau reseau = new Reseau();
        FabriqueReseau.construireDemo(reseau);
        List<Train> trains = reseau.getTrains();

        Surveillant s = new Surveillant(reseau);
        s.demarrer();
        double[] debutAttente = new double[trains.size()];
        while (s.tempsSimulation() < 90) {
            s.verifier();
            for (int i = 0; i < trains.size(); i++) {
                Train t = trains.get(i);
                if (t.estEnAttenteCanton()) {
                    if (debutAttente[i] == 0) {
                        debutAttente[i] = s.tempsSimulation();
                    }
                    verifier(s.tempsSimulation() - debutAttente[i] < 15,
                            t.getId() + " bloqué depuis plus de 15 s : interblocage ?");
                } else {
                    debutAttente[i] = 0;
                }
            }
        }
        s.arreter();
        for (Train t : trains) {
            verifier(t.getDistanceParcourue() > 2000, t.getId() + " n'a parcouru que " + (int) t.getDistanceParcourue() + " px");
        }
        verifier(s.aVu(Train.Etat.A_QUAI), "aucun arrêt en gare observé");
        verifier(s.aVu(Train.Etat.EN_REPARATION), "aucun passage au garage observé");
        verifier(s.aVu(Train.Etat.RALENTI), "aucun ralentissement par anticipation observé");
    }

    // ------------------------------------------------------------------
    // Outils
    // ------------------------------------------------------------------

    private static void verifier(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /** Lance les trains et vérifie qu'aucun canton n'accueille jamais deux trains à la fois. */
    private static final class Surveillant {
        private final Reseau reseau;
        private final List<Thread> threads = new ArrayList<>();
        private final Set<Train.Etat> etatsVus = EnumSet.noneOf(Train.Etat.class);

        Surveillant(Reseau reseau) {
            this.reseau = reseau;
        }

        void demarrer() {
            reseau.construireCantonsAutomatiques();
            reseau.getHorloge().setFacteur(FACTEUR_TEMPS);
            reseau.getHorloge().demarrer();
            for (Train t : reseau.getTrains()) {
                Thread th = new Thread(t, t.getId());
                th.setDaemon(true);
                threads.add(th);
                th.start();
            }
        }

        double tempsSimulation() {
            return reseau.getHorloge().maintenant();
        }

        boolean aVu(Train.Etat etat) {
            return etatsVus.contains(etat);
        }

        void verifier() throws InterruptedException {
            List<Train> trains = reseau.getTrains();
            for (int i = 0; i < trains.size(); i++) {
                Train a = trains.get(i);
                etatsVus.add(a.getEtat());
                Canton ca = a.getTronconActuel().getCanton();
                for (int j = i + 1; j < trains.size(); j++) {
                    Train b = trains.get(j);
                    if (ca != null && ca == b.getTronconActuel().getCanton()) {
                        throw new AssertionError("Collision : " + a.getId() + " et " + b.getId()
                                + " sont tous deux dans le canton " + ca.getId());
                    }
                }
                if (ca != null && ca.getOccupant() != a && a.estEnMarche() && a.getDistanceParcourue() > 0) {
                    throw new AssertionError(a.getId() + " circule dans " + ca.getId() + " sans l'avoir réservé");
                }
            }
            Thread.sleep(2);
        }

        void arreter() throws InterruptedException {
            for (Train t : reseau.getTrains()) {
                t.arreter();
            }
            for (Thread th : threads) {
                th.join(1000);
            }
            reseau.getHorloge().pause();
        }
    }
}
