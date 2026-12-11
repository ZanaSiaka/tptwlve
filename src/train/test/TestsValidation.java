package train.test;

import train.modele.Aiguillage;
import train.modele.Reseau;
import train.modele.Train;
import train.modele.Troncon;
import train.modele.TronconDroit;

/**
 * Suite de tests de validation (étape 8) couvrant :
 * 1. Face à face sur voie unique
 * 2. Convergence vers un aiguillage
 * 3. Train rapide derrière un train lent (ralentissement anticipé)
 */
public class TestsValidation {

    public static void main(String[] args) throws Exception {
        testFaceAFace();
        testConvergenceAiguillage();
        testTrainRapideDerriereLent();
        System.out.println("Tous les tests de validation ont reussi (3/3).");
    }

    private static void testFaceAFace() throws Exception {
        Reseau reseau = new Reseau();

        TronconDroit brancheGauche = new TronconDroit("BG", 20, 200, 0.0, 80);
        Aiguillage a1 = new Aiguillage("A1", 2, 100, 200, 0.0, 80, Math.PI / 4);
        TronconDroit voieUnique = new TronconDroit("VU", 180, 200, 0.0, 120);
        Aiguillage a2 = new Aiguillage("A2", 2, 380, 200, Math.PI, 80, Math.PI / 4);
        TronconDroit brancheDroite = new TronconDroit("BD", 460, 200, Math.PI, 80);

        reseau.ajouterTroncon(brancheGauche);
        reseau.ajouterTroncon(a1);
        reseau.ajouterTroncon(voieUnique);
        reseau.ajouterTroncon(a2);
        reseau.ajouterTroncon(brancheDroite);
        connecterEtConstruireCantons(reseau);

        Train t1 = new Train("T1", 250.0, brancheGauche, reseau);
        Train t2 = new Train("T2", 250.0, brancheDroite, reseau);
        reseau.ajouterTrain(t1);
        reseau.ajouterTrain(t2);

        Thread th1 = new Thread(t1, "T1");
        Thread th2 = new Thread(t2, "T2");
        th1.start();
        th2.start();

        boolean t1Passe = false;
        boolean t2Passe = false;
        for (int i = 0; i < 200; i++) {
            if (t1.getTronconActuel() == voieUnique && t2.getTronconActuel() == voieUnique) {
                throw new AssertionError("Collision face a face sur la voie unique");
            }
            if (t1.getTronconActuel() == brancheDroite) {
                t1Passe = true;
            }
            if (t2.getTronconActuel() == brancheGauche) {
                t2Passe = true;
            }
            if (t1Passe && t2Passe) {
                break;
            }
            Thread.sleep(20);
        }

        arreterTrains(new Train[] { t1, t2 }, new Thread[] { th1, th2 });
        if (!t1Passe || !t2Passe) {
            throw new AssertionError("Echec face a face : t1Passe=" + t1Passe + ", t2Passe=" + t2Passe);
        }
        System.out.println("[OK] Test 1 : Face a face sur voie unique");
    }

    private static void testConvergenceAiguillage() throws Exception {
        Reseau reseau = new Reseau();

        // Aiguillage 2x1 : sortie commune (p0) vers voieUnique, branches p1 et p2
        Aiguillage aig = new Aiguillage("A1", 2, 200, 200, Math.PI, 80, Math.PI / 4);
        TronconDroit voieSortie = new TronconDroit("VS", 200, 200, 0.0, 120);

        var pts = aig.getPointsConnexion();
        // Branche 1 (active initialement : positionActive = 0 -> point 1)
        TronconDroit branche1 = new TronconDroit("B1",
                pts.get(1).getX() - 100 * Math.cos(Math.PI),
                pts.get(1).getY() - 100 * Math.sin(Math.PI),
                Math.PI, 100);
        // Branche 2 (inactive initialement : point 2)
        double angleB2 = pts.get(2).getAngle() + Math.PI;
        TronconDroit branche2 = new TronconDroit("B2",
                pts.get(2).getX() - 100 * Math.cos(angleB2),
                pts.get(2).getY() - 100 * Math.sin(angleB2),
                angleB2, 100);

        reseau.ajouterTroncon(aig);
        reseau.ajouterTroncon(voieSortie);
        reseau.ajouterTroncon(branche1);
        reseau.ajouterTroncon(branche2);
        connecterEtConstruireCantons(reseau);

        Train t1 = new Train("T1", 220.0, branche1, reseau);
        Train t2 = new Train("T2", 220.0, branche2, reseau);
        reseau.ajouterTrain(t1);
        reseau.ajouterTrain(t2);

        Thread th1 = new Thread(t1, "T1");
        Thread th2 = new Thread(t2, "T2");
        th1.start();
        th2.start();

        boolean t1Sorti = false;
        boolean t2Sorti = false;
        boolean bascule = false;
        for (int i = 0; i < 200; i++) {
            if (t1.getTronconActuel() == voieSortie && t2.getTronconActuel() == voieSortie) {
                throw new AssertionError("Collision apres convergence sur l'aiguillage");
            }
            if (t1.getTronconActuel() == voieSortie) {
                t1Sorti = true;
            }
            if (t1Sorti && !bascule) {
                // Bascule l'aiguillage une fois T1 engage sur la voie de sortie
                aig.basculer();
                bascule = true;
            }
            if (t2.getTronconActuel() == voieSortie) {
                t2Sorti = true;
            }
            if (t1Sorti && t2Sorti) {
                break;
            }
            Thread.sleep(20);
        }

        arreterTrains(new Train[] { t1, t2 }, new Thread[] { th1, th2 });
        if (!t1Sorti || !t2Sorti) {
            throw new AssertionError("Echec convergence : t1Sorti=" + t1Sorti + ", t2Sorti=" + t2Sorti);
        }
        System.out.println("[OK] Test 2 : Convergence vers un aiguillage");
    }

    private static void testTrainRapideDerriereLent() throws Exception {
        Reseau reseau = new Reseau();

        TronconDroit tA = new TronconDroit("TA", 0, 200, 0.0, 120);
        TronconDroit tB = new TronconDroit("TB", 120, 200, 0.0, 120);
        TronconDroit tC = new TronconDroit("TC", 240, 200, 0.0, 120);

        reseau.ajouterTroncon(tA);
        reseau.ajouterTroncon(tB);
        reseau.ajouterTroncon(tC);
        connecterEtConstruireCantons(reseau);

        Train lent = new Train("LENT", 50.0, tB, reseau);
        Train rapide = new Train("RAPIDE", 140.0, tA, reseau);
        reseau.ajouterTrain(lent);
        reseau.ajouterTrain(rapide);

        rapide.evaluerAnticipation();
        if (!rapide.estEnRalentissementAnticipe()) {
            throw new AssertionError("Le train rapide devrait ralentir par anticipation derriere le train lent");
        }
        if (rapide.getVitesseEffective() >= 140.0 || rapide.getVitesseEffective() <= 0.0) {
            throw new AssertionError("Vitesse effective invalide : " + rapide.getVitesseEffective());
        }
        System.out.println("[OK] Test 3 : Train rapide derriere un train lent (vitesse reduite a "
                + rapide.getVitesseEffective() + ")");
    }

    private static void connecterEtConstruireCantons(Reseau reseau) {
        for (Troncon t : reseau.getTroncons()) {
            reseau.connecterTroncon(t, 5.0);
        }
        reseau.construireCantonsAutomatiques();
    }

    private static void arreterTrains(Train[] trains, Thread[] threads) throws InterruptedException {
        for (Train t : trains) {
            t.arreter();
        }
        for (Thread th : threads) {
            th.interrupt();
        }
        for (Thread th : threads) {
            th.join(1000);
        }
    }
}
