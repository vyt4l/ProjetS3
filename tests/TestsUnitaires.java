import controleur.ControleurConsole;
import io.ChargeurNiveau;
import io.ConstructeurJeu;
import io.ConvertisseurAction;
import io.FormateurJson;
import io.LecteurActions;
import io.NiveauData;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import modele.Action;
import modele.CaseTerrain;
import modele.Colis;
import modele.Deplacer;
import modele.Deposer;
import modele.Direction;
import modele.Grille;
import modele.Jeu;
import modele.Mur;
import modele.Ouvrir;
import modele.Porte;
import modele.Position;
import modele.Ramasser;
import modele.Robot;
import modele.Sol;
import modele.StationRecharge;
import modele.ZoneLivraison;
import solveur.EtatSolveur;
import solveur.ResultatResolution;
import solveur.Solveur;
import solveur.StatutResolution;
import vue.VueConsole;

/**
 * Suite de tests unitaires Java autonome (sans JUnit ni framework externe).
 * Vérifie l'ensemble des règles du sujet, l'encapsulation, le solveur BFS, les entrées/sorties
 * JSON ainsi que le contrôleur et la vue console en mémoire.
 */
public final class TestsUnitaires {

    @FunctionalInterface
    private interface CasDeTest {
        void executer() throws Exception;
    }

    private static int totalTests = 0;
    private static int testsReussis = 0;
    private static final List<String> echecs = new ArrayList<>();

    private TestsUnitaires() {
    }

    public static void main(String[] args) {
        executerTest("Deplacement bloque et energie", TestsUnitaires::testerDeplacementBloqueEtEnergie);
        executerTest("Station de recharge (energie 1 et visites multiples)",
                TestsUnitaires::testerStationRechargeEnergieUnEtMultiple);
        executerTest("Station de recharge impossible a energie 0",
                TestsUnitaires::testerStationRechargeEnergieZero);
        executerTest("Deplacement sur colis, cle et porte ouverte",
                TestsUnitaires::testerDeplacementSurObjetsEtPorteOuverte);
        executerTest("Actions sans deplacement a energie 0",
                TestsUnitaires::testerActionsSansDeplacementAEnergieZero);
        executerTest("Ramassage simultane colis et cle sur meme case",
                TestsUnitaires::testerRamassageColisEtCleSimultanes);
        executerTest("Ramassage cas limites, cles illimitees et colis sur zone D",
                TestsUnitaires::testerRamassageCasLimitesEtClesIllimitees);
        executerTest("Depot et livraison de colis",
                TestsUnitaires::testerDepotLivraisonEtCasLimites);
        executerTest("Ouverture de portes et cas limites",
                TestsUnitaires::testerOuverturePortesEtCasLimites);
        executerTest("Victoire, copie independante et encapsulation",
                TestsUnitaires::testerVictoireEtEncapsulation);
        executerTest("Invariants Grille et validation Jeu (caseA defensif et ZoneLivraison)",
                TestsUnitaires::testerInvariantsGrilleEtJeu);
        executerTest("Solveur chemins minimaux et cas speciaux",
                TestsUnitaires::testerSolveurCheminsMinimaux);
        executerTest("Solveur etatsExplores, limites et immutabilite",
                TestsUnitaires::testerSolveurEtatsExploresLimitesEtImmutabilite);
        executerTest("Invariants EtatSolveur (valeurs negatives et elements nuls)",
                TestsUnitaires::testerInvariantsEtatSolveur);
        executerTest("ChargeurNiveau et ConstructeurJeu",
                TestsUnitaires::testerChargeurNiveauEtConstructeurJeu);
        executerTest("ConvertisseurAction, LecteurActions et FormateurJson",
                TestsUnitaires::testerConvertisseurLecteurEtFormateurJson);
        executerTest("ControleurConsole et VueConsole en memoire",
                TestsUnitaires::testerControleurEtVueConsole);

        System.out.println("=== Bilan TestsUnitaires : " + testsReussis + "/" + totalTests + " reussis ===");
        if (!echecs.isEmpty()) {
            System.err.println("Echecs detectes :");
            for (String echec : echecs) {
                System.err.println("  - " + echec);
            }
            System.exit(1);
        }
    }

    private static void executerTest(String nom, CasDeTest test) {
        totalTests++;
        try {
            test.executer();
            testsReussis++;
            System.out.println("[OK] " + nom);
        } catch (Throwable erreur) {
            String detail = nom + " -> " + erreur.getClass().getSimpleName() + " : " + erreur.getMessage();
            echecs.add(detail);
            System.out.println("[ECHEC] " + detail);
        }
    }

    private static void verifierVrai(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void verifierFaux(boolean condition, String message) {
        if (condition) {
            throw new AssertionError(message);
        }
    }

    private static void verifierEgal(Object attendu, Object obtenu, String message) {
        if (attendu == null ? obtenu != null : !attendu.equals(obtenu)) {
            throw new AssertionError(message + " (attendu=" + attendu + ", obtenu=" + obtenu + ")");
        }
    }

    private static void verifierException(Class<? extends Throwable> typeAttendu,
            CasDeTest bloc, String message) {
        try {
            bloc.executer();
        } catch (Throwable erreur) {
            if (typeAttendu.isInstance(erreur)) {
                return;
            }
            throw new AssertionError(message + " (exception attendue=" + typeAttendu.getSimpleName()
                    + ", obtenue=" + erreur.getClass().getSimpleName() + " : " + erreur.getMessage() + ")");
        }
        throw new AssertionError(message + " (aucune exception levee)");
    }

    private static Jeu construireJeuDepuisLignes(String nom, int energieMax, String... lignes) {
        NiveauData donnees = new NiveauData(nom, energieMax, Arrays.asList(lignes));
        return ConstructeurJeu.construire(donnees);
    }

    private static Set<Position> ensemblePositions(Position... positions) {
        Set<Position> resultat = new HashSet<>();
        for (Position position : positions) {
            resultat.add(position);
        }
        return resultat;
    }

    private static void verifierSolutionRejouable(Jeu jeuInitial, ResultatResolution resultat,
            int longueurAttendue) {
        verifierEgal(StatutResolution.SOLUTION, resultat.statut(), "Statut SOLUTION attendu");
        verifierEgal(longueurAttendue, resultat.actions().size(), "Longueur minimale inattendue");
        verifierVrai(resultat.etatsExplores() >= 1, "etatsExplores doit etre >= 1");

        Jeu rejeu = jeuInitial.copieIndependante();
        for (Action action : resultat.actions()) {
            verifierVrai(rejeu.executer(action),
                    "Chaque action d'une solution minimale doit reussir : " + action);
        }
        verifierVrai(rejeu.estGagne(), "Le rejeu de la solution doit gagner la partie");
        verifierVrai(rejeu.positionsColisAuSol().isEmpty(), "Plus aucun colis au sol apres victoire");
        verifierFaux(rejeu.robotPorteColis(), "Le robot ne doit plus porter de colis apres victoire");
    }

    // -------------------------------------------------------------------------
    // 1. Deplacements et energie
    // -------------------------------------------------------------------------

    private static void testerDeplacementBloqueEtEnergie() {
        Jeu jeuMurs = construireJeuDepuisLignes(
                "Mur et porte fermee",
                5,
                "######",
                "#RXPD#",
                "######");
        verifierFaux(jeuMurs.executer(new Deplacer(Direction.HAUT)), "Mur au nord infranchissable");
        verifierFaux(jeuMurs.executer(new Deplacer(Direction.BAS)), "Mur au sud infranchissable");
        verifierFaux(jeuMurs.executer(new Deplacer(Direction.GAUCHE)), "Mur a l'ouest infranchissable");
        verifierFaux(jeuMurs.executer(new Deplacer(Direction.DROITE)), "Porte fermee infranchissable");
        verifierEgal(new Position(1, 1), jeuMurs.positionRobot(), "Position inchangee apres blocages");
        verifierEgal(5, jeuMurs.energieRobot(), "Aucune energie depensee lors de deplacements bloques");

        // Grille sans murs d'enceinte : sortie interdite sur les 4 bords
        Jeu sansBord = construireJeuDepuisLignes(
                "Sans bordure",
                6,
                "RP",
                ".D");
        verifierFaux(sansBord.executer(new Deplacer(Direction.HAUT)), "Sortie par le bord haut interdite");
        verifierFaux(sansBord.executer(new Deplacer(Direction.GAUCHE)), "Sortie par le bord gauche interdite");
        verifierEgal(new Position(0, 0), sansBord.positionRobot(), "Position inchangee au coin haut-gauche");
        verifierEgal(6, sansBord.energieRobot(), "Energie inchangee apres sortie bloquee haut/gauche");

        verifierVrai(sansBord.executer(new Deplacer(Direction.DROITE)), "Deplacement vers (0,1)");
        verifierVrai(sansBord.executer(new Deplacer(Direction.BAS)), "Deplacement vers (1,1)");
        verifierEgal(new Position(1, 1), sansBord.positionRobot(), "Robot au coin bas-droit");
        verifierEgal(4, sansBord.energieRobot(), "Deux deplacements consomment 2 d'energie");

        verifierFaux(sansBord.executer(new Deplacer(Direction.DROITE)), "Sortie par le bord droit interdite");
        verifierFaux(sansBord.executer(new Deplacer(Direction.BAS)), "Sortie par le bord bas interdite");
        verifierEgal(new Position(1, 1), sansBord.positionRobot(), "Position inchangee au coin bas-droit");
        verifierEgal(4, sansBord.energieRobot(), "Energie inchangee apres sortie bloquee bas/droite");
    }

    private static void testerStationRechargeEnergieUnEtMultiple() {
        Jeu jeu = construireJeuDepuisLignes(
                "Recharge multiple",
                2,
                "#######",
                "#R.CPD#",
                "#######");
        // Energie initiale = 2 -> un pas a droite (energie = 1) -> un pas sur C (paie 1 -> 0 -> recharge a 2)
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Pas vers (1,2)");
        verifierEgal(1, jeu.energieRobot(), "Energie = 1 avant d'entrer sur C");
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Entree sur C avec energie == 1");
        verifierEgal(new Position(1, 3), jeu.positionRobot(), "Robot sur la station C");
        verifierEgal(2, jeu.energieRobot(), "Energie rechargee a energieMax (2) apres paiement du pas");

        // Sortie puis deuxieme visite de la meme station C avec energie == 1
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Pas vers P (1,4)");
        verifierEgal(1, jeu.energieRobot(), "Energie = 1 sur P");
        verifierVrai(jeu.executer(new Deplacer(Direction.GAUCHE)), "Retour sur C avec energie == 1");
        verifierEgal(new Position(1, 3), jeu.positionRobot(), "Robot de retour sur C");
        verifierEgal(2, jeu.energieRobot(), "Deuxieme visite de C recharge aussi a energieMax");
    }

    private static void testerStationRechargeEnergieZero() {
        Jeu jeu = construireJeuDepuisLignes(
                "Recharge bloquee a zero",
                1,
                "######",
                "#R.CP#",
                "#...D#",
                "######");
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Pas vers (1,2), energie tombe a 0");
        verifierEgal(0, jeu.energieRobot(), "Energie exactement a 0");
        verifierFaux(jeu.executer(new Deplacer(Direction.DROITE)),
                "Impossible d'entrer sur C avec energie == 0");
        verifierEgal(new Position(1, 2), jeu.positionRobot(), "Position inchangee devant C");
        verifierEgal(0, jeu.energieRobot(), "Energie reste a 0 (aucune recharge)");
    }

    private static void testerDeplacementSurObjetsEtPorteOuverte() {
        Jeu jeu = construireJeuDepuisLignes(
                "Objets et porte",
                10,
                "########",
                "#RPKX.D#",
                "########");
        // Marcher sur P puis K sans ramasser ne bloque pas et laisse les objets au sol
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Deplacement sur P autorise");
        verifierVrai(jeu.aColisAuSol(new Position(1, 2)), "Le colis reste au sol sans Ramasser");
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Deplacement sur K autorise");
        verifierVrai(jeu.aCleAuSol(new Position(1, 3)), "La cle reste au sol sans Ramasser");
        verifierEgal(8, jeu.energieRobot(), "Deux deplacements coutent 2 d'energie");

        // Ouvrir X puis traverser la porte ouverte
        verifierVrai(jeu.executer(new Ramasser()), "Ramassage de la cle");
        verifierVrai(jeu.executer(new Ouvrir(Direction.DROITE)), "Ouverture de la porte X");
        verifierEgal(8, jeu.energieRobot(), "Ramasser et Ouvrir ne coutent pas d'energie");
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Passage sur la porte ouverte");
        verifierEgal(new Position(1, 4), jeu.positionRobot(), "Robot sur la case de la porte ouverte");
        verifierEgal(7, jeu.energieRobot(), "Entrer sur une porte ouverte coute 1 d'energie");
    }

    // -------------------------------------------------------------------------
    // 2. Actions a energie 0
    // -------------------------------------------------------------------------

    private static void testerActionsSansDeplacementAEnergieZero() {
        // Test A : Ramasser (colis+cle) et Ouvrir a energie == 0
        CaseTerrain[][] casesA = {
            {new Sol(), new Sol(), new Porte(), new ZoneLivraison(), new StationRecharge()}
        };
        Map<Position, Colis> colisA = new HashMap<>();
        colisA.put(new Position(0, 1), new Colis(0));
        Set<Position> clesA = ensemblePositions(new Position(0, 1));
        Jeu jeuA = new Jeu("Zero energie ramasser ouvrir",
                new Grille(casesA, colisA, clesA),
                new Robot(new Position(0, 0), 1));

        verifierVrai(jeuA.executer(new Deplacer(Direction.DROITE)), "Avance sur (0,1), energie -> 0");
        verifierEgal(0, jeuA.energieRobot(), "Energie exactement 0");
        verifierVrai(jeuA.executer(new Ramasser()), "Ramasser colis+cle reussit a energie 0");
        verifierVrai(jeuA.robotPorteColis(), "Colis ramasse a energie 0");
        verifierEgal(1, jeuA.clesRobot(), "Cle ramassee a energie 0");
        verifierEgal(0, jeuA.energieRobot(), "Energie toujours 0 apres Ramasser");

        verifierVrai(jeuA.executer(new Ouvrir(Direction.DROITE)), "Ouvrir porte adjacente reussit a energie 0");
        verifierEgal(0, jeuA.clesRobot(), "Cle consommee");
        verifierVrai(jeuA.positionsPortesOuvertes().contains(new Position(0, 2)), "Porte (0,2) ouverte");
        verifierEgal(0, jeuA.energieRobot(), "Energie toujours 0 apres Ouvrir");

        // Deplacement toujours impossible a energie 0 meme vers sol ou porte ouverte
        verifierFaux(jeuA.executer(new Deplacer(Direction.GAUCHE)), "Deplacement vers Sol impossible a energie 0");
        verifierFaux(jeuA.executer(new Deplacer(Direction.DROITE)), "Deplacement vers porte ouverte impossible a energie 0");
        verifierEgal(new Position(0, 1), jeuA.positionRobot(), "Position inchangee a energie 0");

        // Test B : Deposer sur D a energie == 0
        Jeu jeuB = construireJeuDepuisLignes(
                "Zero energie deposer",
                2,
                "#####",
                "#RPD#",
                "#####");
        verifierVrai(jeuB.executer(new Deplacer(Direction.DROITE)), "Deplacement sur P (energie 1)");
        verifierVrai(jeuB.executer(new Ramasser()), "Ramassage du colis (energie 1)");
        verifierVrai(jeuB.executer(new Deplacer(Direction.DROITE)), "Deplacement sur D (energie 0)");
        verifierEgal(0, jeuB.energieRobot(), "Energie 0 sur la zone D");
        verifierVrai(jeuB.executer(new Deposer()), "Deposer sur D reussit a energie 0");
        verifierVrai(jeuB.estGagne(), "Victoire atteinte a energie 0");
        verifierEgal(0, jeuB.energieRobot(), "Energie reste 0 apres Deposer");
    }

    // -------------------------------------------------------------------------
    // 3. Ramassage (colis, cles, cas simultanes)
    // -------------------------------------------------------------------------

    private static void testerRamassageColisEtCleSimultanes() {
        // Cas 1 : mains vides -> prend colis ET cle en un seul Ramasser
        CaseTerrain[][] cases1 = {
            {new Sol(), new Sol(), new ZoneLivraison()}
        };
        Map<Position, Colis> colis1 = new HashMap<>();
        colis1.put(new Position(0, 1), new Colis(0));
        Set<Position> cles1 = ensemblePositions(new Position(0, 1));
        Jeu jeu1 = new Jeu("Simultane mains vides",
                new Grille(cases1, colis1, cles1),
                new Robot(new Position(0, 0), 5));

        verifierVrai(jeu1.executer(new Deplacer(Direction.DROITE)), "Arrivee sur la case (0,1)");
        verifierVrai(jeu1.executer(new Ramasser()), "Ramasser prend a la fois le colis et la cle");
        verifierVrai(jeu1.robotPorteColis(), "Le robot porte le colis");
        verifierEgal(1, jeu1.clesRobot(), "Le robot a pris la cle");
        verifierFaux(jeu1.aColisAuSol(new Position(0, 1)), "Plus de colis au sol en (0,1)");
        verifierFaux(jeu1.aCleAuSol(new Position(0, 1)), "Plus de cle au sol en (0,1)");

        // Cas 2 : porte deja un colis -> prend UNIQUEMENT la cle, laisse le colis au sol
        CaseTerrain[][] cases2 = {
            {new Sol(), new Sol(), new Sol(), new ZoneLivraison()}
        };
        Map<Position, Colis> colis2 = new HashMap<>();
        colis2.put(new Position(0, 1), new Colis(0));
        colis2.put(new Position(0, 2), new Colis(1));
        Set<Position> cles2 = ensemblePositions(new Position(0, 2));
        Jeu jeu2 = new Jeu("Simultane mains pleines",
                new Grille(cases2, colis2, cles2),
                new Robot(new Position(0, 0), 10));

        verifierVrai(jeu2.executer(new Deplacer(Direction.DROITE)), "Arrivee sur colis 0");
        verifierVrai(jeu2.executer(new Ramasser()), "Prise du colis 0");
        verifierVrai(jeu2.executer(new Deplacer(Direction.DROITE)), "Arrivee sur (0,2) avec colis 1 + cle");
        verifierVrai(jeu2.executer(new Ramasser()), "Ramasser reussit en prenant uniquement la cle");
        verifierVrai(jeu2.robotPorteColis(), "Le robot porte toujours son colis");
        verifierEgal(1, jeu2.clesRobot(), "Le robot a recupere la cle");
        verifierVrai(jeu2.aColisAuSol(new Position(0, 2)), "Le second colis reste bien au sol");
        verifierFaux(jeu2.aCleAuSol(new Position(0, 2)), "La cle a bien ete retiree du sol");

        // Nouveau Ramasser sur cette case (colis seulement, mains pleines) -> echec
        verifierFaux(jeu2.executer(new Ramasser()), "Impossible de prendre un second colis");
        verifierVrai(jeu2.aColisAuSol(new Position(0, 2)), "Le colis reste au sol apres echec");
    }

    private static void testerRamassageCasLimitesEtClesIllimitees() {
        // Case vide -> false; colis seul mains pleines -> false; cles illimitees (3 cles)
        Jeu jeu = construireJeuDepuisLignes(
                "Cles multiples",
                15,
                "#########",
                "#RKKKPPD#",
                "#########");
        verifierFaux(jeu.executer(new Ramasser()), "Ramasser sur case vide retourne false");
        verifierEgal(0, jeu.clesRobot(), "Aucune cle apres ramassage vide");
        verifierFaux(jeu.robotPorteColis(), "Aucun colis apres ramassage vide");

        for (int i = 1; i <= 3; i++) {
            verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Avance sur cle " + i);
            verifierVrai(jeu.executer(new Ramasser()), "Ramassage de la cle " + i);
            verifierEgal(i, jeu.clesRobot(), "Nombre de cles porte = " + i);
        }
        verifierVrai(jeu.positionsClesAuSol().isEmpty(), "Toutes les cles ramassees");

        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Avance sur P1");
        verifierVrai(jeu.executer(new Ramasser()), "Ramassage P1");
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Avance sur P2");
        verifierFaux(jeu.executer(new Ramasser()), "Impossible de porter deux colis simultanement");
        verifierVrai(jeu.aColisAuSol(new Position(1, 6)), "P2 reste au sol");

        // Colis directement pose sur une zone de livraison D (mentionne dans sujet_robot.pdf p.1)
        CaseTerrain[][] casesD = {
            {new Sol(), new ZoneLivraison()}
        };
        Map<Position, Colis> colisD = new HashMap<>();
        colisD.put(new Position(0, 1), new Colis(0));
        Jeu jeuColisSurD = new Jeu("Colis sur D",
                new Grille(casesD, colisD, Collections.emptySet()),
                new Robot(new Position(0, 0), 5));
        verifierVrai(jeuColisSurD.executer(new Deplacer(Direction.DROITE)), "Entree sur D contenant un colis");
        verifierVrai(jeuColisSurD.executer(new Ramasser()), "Ramassage du colis sur D");
        verifierVrai(jeuColisSurD.executer(new Deposer()), "Livraison immediate du colis sur D");
        verifierVrai(jeuColisSurD.estGagne(), "Partie gagnee apres livraison sur D");
    }

    // -------------------------------------------------------------------------
    // 4. Livraison / Depot
    // -------------------------------------------------------------------------

    private static void testerDepotLivraisonEtCasLimites() {
        // Test depots invalides sur Sol, StationRecharge, Porte ouverte, et D mains vides
        Jeu jeu = construireJeuDepuisLignes(
                "Depots divers",
                20,
                "##########",
                "#RPKXCDPP#",
                "##########");
        // Mains vides sur Sol
        verifierFaux(jeu.executer(new Deposer()), "Deposer mains vides sur Sol retourne false");

        // Prendre P1 (1,2)
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Vers P1");
        verifierVrai(jeu.executer(new Ramasser()), "Ramasse P1");
        verifierFaux(jeu.executer(new Deposer()), "Deposer sur Sol retourne false");
        verifierVrai(jeu.robotPorteColis(), "Colis toujours porte apres echec sur Sol");

        // Prendre K (1,3), ouvrir X (1,4), entrer sur X ouverte, tenter Deposer
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Vers K");
        verifierVrai(jeu.executer(new Ramasser()), "Ramasse K tout en portant P1");
        verifierVrai(jeu.executer(new Ouvrir(Direction.DROITE)), "Ouvre X");
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Entre sur X ouverte");
        verifierFaux(jeu.executer(new Deposer()), "Deposer sur Porte ouverte retourne false");
        verifierVrai(jeu.robotPorteColis(), "Colis toujours porte apres echec sur Porte");

        // Entrer sur C (1,5), tenter Deposer
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Entre sur C");
        verifierFaux(jeu.executer(new Deposer()), "Deposer sur StationRecharge retourne false");
        verifierVrai(jeu.robotPorteColis(), "Colis toujours porte apres echec sur C");

        // Entrer sur D (1,6) et livrer P1
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Entre sur D");
        verifierVrai(jeu.executer(new Deposer()), "Livraison P1 sur D reussit");
        verifierFaux(jeu.robotPorteColis(), "Mains vides apres livraison");
        verifierEgal(1, jeu.colisLivres(), "1 colis livre");
        verifierFaux(jeu.positionsColisAuSol().contains(new Position(1, 6)),
                "Un colis livre n'apparait pas dans colisAuSol");
        verifierFaux(jeu.estGagne(), "Pas encore gagne : 2 colis restants");

        // Deposer sur D sans colis -> false
        verifierFaux(jeu.executer(new Deposer()), "Deposer sur D sans colis retourne false");
        verifierEgal(1, jeu.colisLivres(), "colisLivres inchange apres echec");

        // Livrer P2 et P3 sur la MEME zone D
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Vers P2 (1,7)");
        verifierVrai(jeu.executer(new Ramasser()), "Ramasse P2");
        verifierVrai(jeu.executer(new Deplacer(Direction.GAUCHE)), "Retour sur D (1,6)");
        verifierVrai(jeu.executer(new Deposer()), "Livraison P2 sur la meme zone D");
        verifierEgal(2, jeu.colisLivres(), "2 colis livres sur la meme zone D");
        verifierFaux(jeu.estGagne(), "Encore 1 colis a livrer");

        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Vers (1,7)");
        verifierVrai(jeu.executer(new Deplacer(Direction.DROITE)), "Vers P3 (1,8)");
        verifierVrai(jeu.executer(new Ramasser()), "Ramasse P3");
        verifierVrai(jeu.executer(new Deplacer(Direction.GAUCHE)), "Vers (1,7)");
        verifierVrai(jeu.executer(new Deplacer(Direction.GAUCHE)), "Retour sur D (1,6)");
        verifierVrai(jeu.executer(new Deposer()), "Livraison P3 sur la meme zone D");
        verifierEgal(3, jeu.colisLivres(), "3 colis livres sur la meme zone D");
        verifierVrai(jeu.estGagne(), "Victoire apres livraison des 3 colis");
    }

    // -------------------------------------------------------------------------
    // 5. Ouverture de portes
    // -------------------------------------------------------------------------

    private static void testerOuverturePortesEtCasLimites() {
        // 4 portes autour du robot dans les 4 directions + test sans cle + test porte deja ouverte
        CaseTerrain[][] cases = {
            {new Mur(), new Porte(), new Sol()},
            {new Porte(), new Sol(), new Porte()},
            {new Sol(), new Porte(), new ZoneLivraison()}
        };
        Map<Position, Colis> colis = new HashMap<>();
        colis.put(new Position(0, 2), new Colis(0));
        Set<Position> cles = ensemblePositions(new Position(1, 1));
        Jeu jeu = new Jeu("Quatre portes",
                new Grille(cases, colis, cles),
                new Robot(new Position(1, 1), 10));

        // Sans cle -> echec
        verifierFaux(jeu.executer(new Ouvrir(Direction.HAUT)), "Impossible d'ouvrir sans cle");
        verifierFaux(jeu.caseA(new Position(0, 1)).estFranchissable(), "Porte reste fermee sans cle");
        verifierEgal(0, jeu.clesRobot(), "Toujours 0 cle");
        verifierVrai(jeu.positionsPortesOuvertes().isEmpty(), "Aucune porte ouverte");

        // Prend 1 cle, ouvre HAUT, retente d'ouvrir HAUT avec une 2e cle -> echec sans consommer
        verifierVrai(jeu.executer(new Ramasser()), "Ramasse la cle en (1,1)");
        verifierEgal(1, jeu.clesRobot(), "1 cle disponible");
        verifierVrai(jeu.executer(new Ouvrir(Direction.HAUT)), "Ouverture porte HAUT reussit");
        verifierEgal(0, jeu.clesRobot(), "Cle consommee");
        verifierVrai(jeu.caseA(new Position(0, 1)).estFranchissable(), "Porte (0,1) devenue franchissable");
        verifierVrai(jeu.caseA(new Position(0, 1)).estPorteOuverte(), "Porte (0,1) marquee ouverte");
        verifierEgal(ensemblePositions(new Position(0, 1)), jeu.positionsPortesOuvertes(),
                "positionsPortesOuvertes contient (0,1)");

        // Test ouvrir sur toutes cibles non-portes (Mur, Sol, StationRecharge, ZoneLivraison, hors-limites)
        // et porte deja ouverte, avec 4 cles disponibles
        CaseTerrain[][] casesCibles = {
            {new Mur(), new Sol(), new StationRecharge()},
            {new ZoneLivraison(), new Sol(), new Porte(true)},
            {new Porte(), new Porte(), new Porte()}
        };
        Map<Position, Colis> colisCibles = new HashMap<>();
        colisCibles.put(new Position(0, 1), new Colis(0));
        Robot robotAvecCles = new Robot(new Position(1, 1), 10);
        robotAvecCles.ajouterCle();
        robotAvecCles.ajouterCle();
        robotAvecCles.ajouterCle();
        robotAvecCles.ajouterCle();
        Jeu jeuCibles = new Jeu("Cibles invalides ouverture",
                new Grille(casesCibles, colisCibles, Collections.emptySet()),
                robotAvecCles);

        // (1,1) voisins : HAUT=(0,1) Sol, GAUCHE=(1,0) ZoneLivraison, DROITE=(1,2) Porte deja ouverte, BAS=(2,1) Porte fermee
        verifierFaux(jeuCibles.executer(new Ouvrir(Direction.HAUT)), "Ouvrir Sol retourne false");
        verifierFaux(jeuCibles.executer(new Ouvrir(Direction.GAUCHE)), "Ouvrir ZoneLivraison retourne false");
        verifierFaux(jeuCibles.executer(new Ouvrir(Direction.DROITE)), "Ouvrir Porte deja ouverte retourne false");
        verifierEgal(4, jeuCibles.clesRobot(), "Aucune cle consommee sur cibles invalides ou porte ouverte");

        // Deplacement en (0,1) : GAUCHE=(0,0) Mur, DROITE=(0,2) StationRecharge, HAUT=(-1,1) hors limites
        verifierVrai(jeuCibles.executer(new Deplacer(Direction.HAUT)), "Vers (0,1)");
        verifierFaux(jeuCibles.executer(new Ouvrir(Direction.GAUCHE)), "Ouvrir Mur retourne false");
        verifierFaux(jeuCibles.executer(new Ouvrir(Direction.DROITE)), "Ouvrir StationRecharge retourne false");
        verifierFaux(jeuCibles.executer(new Ouvrir(Direction.HAUT)), "Ouvrir hors limites retourne false");
        verifierEgal(4, jeuCibles.clesRobot(), "Toujours 4 cles intactes");

        // Retour en (1,1), ouverture BAS (2,1), puis aller en (2,1), ouverture GAUCHE (2,0) et DROITE (2,2)
        verifierVrai(jeuCibles.executer(new Deplacer(Direction.BAS)), "Retour en (1,1)");
        verifierVrai(jeuCibles.executer(new Ouvrir(Direction.BAS)), "Ouvre porte BAS (2,1)");
        verifierVrai(jeuCibles.executer(new Deplacer(Direction.BAS)), "Entre sur porte ouverte (2,1)");
        verifierVrai(jeuCibles.executer(new Ouvrir(Direction.GAUCHE)), "Ouvre porte GAUCHE (2,0)");
        verifierVrai(jeuCibles.executer(new Ouvrir(Direction.DROITE)), "Ouvre porte DROITE (2,2)");
        verifierEgal(1, jeuCibles.clesRobot(), "3 cles consommees pour 3 portes");
        verifierEgal(
                ensemblePositions(
                        new Position(1, 2), new Position(2, 1), new Position(2, 0), new Position(2, 2)),
                jeuCibles.positionsPortesOuvertes(),
                "Les 4 portes ouvertes sont bien listees");
    }

    // -------------------------------------------------------------------------
    // 6. Victoire, copie independante et encapsulation
    // -------------------------------------------------------------------------

    private static void testerVictoireEtEncapsulation() {
        // Isolation du constructeur de Jeu vis-a-vis des references externes
        Porte porteOriginale = new Porte();
        CaseTerrain[][] tableauCases = {
            {new Sol(), porteOriginale, new ZoneLivraison()}
        };
        Map<Position, Colis> mapColis = new HashMap<>();
        mapColis.put(new Position(0, 0), new Colis(0));
        Set<Position> setCles = ensemblePositions(new Position(0, 0));
        Grille grilleOriginale = new Grille(tableauCases, mapColis, setCles);
        Robot robotOriginal = new Robot(new Position(0, 0), 5);
        Jeu jeu = new Jeu("Encapsulation", grilleOriginale, robotOriginal);

        // Muter les objets externes apres creation du Jeu
        porteOriginale.ouvrir();
        tableauCases[0][0] = new Mur();
        mapColis.clear();
        setCles.clear();
        grilleOriginale.retirerColis(new Position(0, 0));
        grilleOriginale.retirerCle(new Position(0, 0));
        robotOriginal.ajouterCle();
        robotOriginal.consommerEnergie();

        verifierFaux(jeu.caseA(new Position(0, 1)).estPorteOuverte(),
                "Ouvrir la porte source ne doit pas ouvrir la porte interne de Jeu");
        verifierVrai(jeu.aColisAuSol(new Position(0, 0)), "Colis interne protege");
        verifierVrai(jeu.aCleAuSol(new Position(0, 0)), "Cle interne protegee");
        verifierEgal(0, jeu.clesRobot(), "Cles du robot interne protegees");
        verifierEgal(5, jeu.energieRobot(), "Energie du robot interne protegee");

        // Jeu.caseA(pos) retourne une copie defensive : ouvrir la porte retournee ne mute pas Jeu
        CaseTerrain caseCopiee = jeu.caseA(new Position(0, 1));
        verifierVrai(caseCopiee instanceof Porte, "La case (0,1) est une Porte");
        verifierVrai(caseCopiee.ouvrir(), "On peut muter la copie retournee");
        verifierFaux(jeu.caseA(new Position(0, 1)).estPorteOuverte(),
                "Muter la Porte retournee par Jeu.caseA ne doit PAS muter Jeu");
        verifierVrai(jeu.positionsPortesOuvertes().isEmpty(),
                "positionsPortesOuvertes reste vide");

        // Ensembles retournes non modifiables
        verifierException(UnsupportedOperationException.class,
                () -> jeu.positionsColisAuSol().add(new Position(0, 2)),
                "positionsColisAuSol doit rejeter add");
        verifierException(UnsupportedOperationException.class,
                () -> jeu.positionsColisAuSol().clear(),
                "positionsColisAuSol doit rejeter clear");
        verifierException(UnsupportedOperationException.class,
                () -> jeu.positionsClesAuSol().remove(new Position(0, 0)),
                "positionsClesAuSol doit rejeter remove");
        verifierException(UnsupportedOperationException.class,
                () -> jeu.positionsPortesOuvertes().add(new Position(0, 1)),
                "positionsPortesOuvertes doit rejeter add");

        // Jeu.copieIndependante() isole entierement deux branches
        Jeu brancheA = jeu.copieIndependante();
        Jeu brancheB = jeu.copieIndependante();

        verifierVrai(brancheA.executer(new Ramasser()), "Branche A ramasse colis + cle");
        verifierVrai(brancheA.executer(new Ouvrir(Direction.DROITE)), "Branche A ouvre la porte");
        verifierVrai(brancheA.executer(new Deplacer(Direction.DROITE)), "Branche A traverse la porte");
        verifierVrai(brancheA.executer(new Deplacer(Direction.DROITE)), "Branche A arrive sur D");
        verifierVrai(brancheA.executer(new Deposer()), "Branche A livre et gagne");
        verifierVrai(brancheA.estGagne(), "Branche A est gagnee");

        // Extra action apres victoire : reste gagne
        verifierVrai(brancheA.executer(new Deplacer(Direction.GAUCHE)), "Action supplementaire apres victoire");
        verifierVrai(brancheA.estGagne(), "estGagne reste true apres action supplementaire");

        // L'original et la branche B sont totalement intacts
        for (Jeu intact : Arrays.asList(jeu, brancheB)) {
            verifierFaux(intact.estGagne(), "Branche intacte non gagnee");
            verifierEgal(new Position(0, 0), intact.positionRobot(), "Position intacte");
            verifierEgal(5, intact.energieRobot(), "Energie intacte");
            verifierFaux(intact.robotPorteColis(), "Aucun colis porte");
            verifierEgal(0, intact.clesRobot(), "0 cle portee");
            verifierEgal(0, intact.colisLivres(), "0 colis livre");
            verifierVrai(intact.aColisAuSol(new Position(0, 0)), "Colis toujours au sol");
            verifierVrai(intact.aCleAuSol(new Position(0, 0)), "Cle toujours au sol");
            verifierFaux(intact.caseA(new Position(0, 1)).estPorteOuverte(), "Porte toujours fermee");
            verifierVrai(intact.positionsPortesOuvertes().isEmpty(), "Aucune porte ouverte");
        }
    }

    private static void testerInvariantsGrilleEtJeu() {
        // 1. Grille.caseA(Position) retourne une copie defensive
        CaseTerrain[][] casesPorte = {
            {new Sol(), new Porte(), new ZoneLivraison()}
        };
        Grille grilleAvecPorte = new Grille(
                casesPorte, Collections.emptyMap(), Collections.emptySet());
        Position posPorte = new Position(0, 1);

        CaseTerrain caseRetournee = grilleAvecPorte.caseA(posPorte);
        verifierVrai(caseRetournee instanceof Porte, "Grille.caseA(0,1) doit retourner une Porte");
        Porte porteCopiee = (Porte) caseRetournee;
        verifierFaux(porteCopiee.estPorteOuverte(),
                "La Porte retournee par Grille.caseA est initialement fermee");
        verifierVrai(porteCopiee.ouvrir(),
                "Appeler ouvrir() sur la Porte retournee par Grille.caseA reussit sur la copie");
        verifierVrai(porteCopiee.estPorteOuverte(),
                "La copie locale de la Porte passe a l'etat ouvert");
        verifierFaux(grilleAvecPorte.caseA(posPorte).estPorteOuverte(),
                "La Porte interne de Grille reste fermee apres mutation de la copie");
        verifierFaux(grilleAvecPorte.caseA(posPorte).estFranchissable(),
                "La Porte interne de Grille reste infranchissable apres mutation de la copie");
        verifierVrai(grilleAvecPorte.positionsPortesOuvertes().isEmpty(),
                "Grille.positionsPortesOuvertes() reste vide apres mutation de la copie");

        // 2. Grille.aZoneLivraison() retourne true/false avec precision
        CaseTerrain[][] casesSansZone = {
            {new Sol(), new Sol(), new Mur()},
            {new Porte(), new StationRecharge(), new Sol()}
        };
        Map<Position, Colis> unColis = new HashMap<>();
        unColis.put(new Position(0, 1), new Colis(0));
        Grille grilleSansZone = new Grille(casesSansZone, unColis, Collections.emptySet());
        verifierFaux(grilleSansZone.aZoneLivraison(),
                "Grille sans ZoneLivraison doit retourner aZoneLivraison() == false");

        CaseTerrain[][] casesAvecZone = {
            {new Sol(), new Sol(), new Mur()},
            {new Porte(), new StationRecharge(), new ZoneLivraison()}
        };
        Grille grilleAvecZone = new Grille(casesAvecZone, unColis, Collections.emptySet());
        verifierVrai(grilleAvecZone.aZoneLivraison(),
                "Grille avec une ZoneLivraison doit retourner aZoneLivraison() == true");
        verifierVrai(grilleAvecPorte.aZoneLivraison(),
                "Grille.aZoneLivraison() retourne true lorsqu'une ZoneLivraison est presente");

        // 3. new Jeu(...) rejette une Grille sans ZoneLivraison avec IllegalArgumentException
        verifierException(IllegalArgumentException.class,
                () -> new Jeu("Sans zone de livraison", grilleSansZone, new Robot(new Position(0, 0), 5)),
                "new Jeu(...) doit lever IllegalArgumentException si la Grille n'a pas de ZoneLivraison");

        // Construction reussie lorsque la Grille possede bien une ZoneLivraison
        Jeu jeuValide = new Jeu("Avec zone de livraison", grilleAvecZone, new Robot(new Position(0, 0), 5));
        verifierEgal(1, jeuValide.nombreInitialColis(),
                "Un Jeu valide avec ZoneLivraison est correctement construit");
    }

    // -------------------------------------------------------------------------
    // 7. Solveur BFS
    // -------------------------------------------------------------------------

    private static void testerSolveurCheminsMinimaux() {
        Solveur solveur = new Solveur();

        // A. Choix entre chemin court et chemin long
        Jeu courtVsLong = construireJeuDepuisLignes(
                "Court vs long",
                20,
                "#######",
                "#R.P.D#",
                "#.#.#.#",
                "#.....#",
                "#######");
        // Optimal : DROITE, DROITE, RAMASSER, DROITE, DROITE, DEPOSER = 6
        verifierSolutionRejouable(courtVsLong, solveur.resoudre(courtVsLong), 6);

        // B. Detour obligatoire par station de recharge C
        // Direct R(1,1)->P(1,4)->D(1,6) = 5 pas > energieMax (4).
        // Via C(2,3) : 3 pas vers C (recharge a 4) + 2 pas vers P + RAM + 2 pas vers D + DEP = 9 actions.
        Jeu detourRechargeForce = construireJeuDepuisLignes(
                "Detour recharge force",
                4,
                "########",
                "#R..P.D#",
                "#..C...#",
                "########");
        verifierSolutionRejouable(detourRechargeForce, solveur.resoudre(detourRechargeForce), 9);

        // C. Choix entre ouvrir une porte vs contourner (les deux sens)
        Jeu ouvrirPlusCourt = construireJeuDepuisLignes(
                "Ouvrir plus court",
                15,
                "#######",
                "#RKXPD#",
                "#..#..#",
                "#.....#",
                "#######");
        // Via porte : 8 actions ; contournement : 10 actions -> optimal = 8
        verifierSolutionRejouable(ouvrirPlusCourt, solveur.resoudre(ouvrirPlusCourt), 8);

        Jeu contournerPlusCourt = construireJeuDepuisLignes(
                "Contourner plus court",
                15,
                "#######",
                "#KRXPD#",
                "#.....#",
                "#######");
        // Contournement via ligne 2 : BAS, DROITE, DROITE, HAUT, RAMASSER, DROITE, DEPOSER = 7 actions
        // Via cle + porte : 9 actions -> optimal = 7
        verifierSolutionRejouable(contournerPlusCourt, solveur.resoudre(contournerPlusCourt), 7);

        // D. Colis et cle simultanes sur la MEME case (new Grille)
        CaseTerrain[][] casesPK = {
            {new Sol(), new Sol(), new Porte(), new ZoneLivraison()}
        };
        Map<Position, Colis> colisPK = new HashMap<>();
        colisPK.put(new Position(0, 1), new Colis(0));
        Set<Position> clesPK = ensemblePositions(new Position(0, 1));
        Jeu jeuPK = new Jeu("Simultane PK solveur",
                new Grille(casesPK, colisPK, clesPK),
                new Robot(new Position(0, 0), 5));
        // Optimal : DROITE(0,1), RAMASSER(prend P+K!), OUVRIR_DROITE(0,2), DROITE(0,2), DROITE(0,3), DEPOSER = 6
        verifierSolutionRejouable(jeuPK, solveur.resoudre(jeuPK), 6);

        // E. Grille sans murs de bordure
        Jeu sansBord = construireJeuDepuisLignes(
                "Sans bordure solveur",
                5,
                "RP.",
                "..D");
        // Optimal : DROITE, RAMASSER, DROITE/BAS, BAS/DROITE, DEPOSER = 5
        verifierSolutionRejouable(sansBord, solveur.resoudre(sansBord), 5);
    }

    private static void testerSolveurEtatsExploresLimitesEtImmutabilite() {
        // A. Validation limite < 1
        verifierException(IllegalArgumentException.class, () -> new Solveur(0), "limite 0 interdite");
        verifierException(IllegalArgumentException.class, () -> new Solveur(-3), "limite negative interdite");

        // B. Niveau enferme : exactement 1 etat explore, aucune_solution meme avec limite == 1
        Jeu enferme = construireJeuDepuisLignes(
                "Enferme",
                8,
                "#######",
                "#R#P.D#",
                "#######");
        ResultatResolution resEnferme = new Solveur().resoudre(enferme);
        verifierEgal(StatutResolution.AUCUNE_SOLUTION, resEnferme.statut(), "Enferme doit etre insoluble");
        verifierVrai(resEnferme.actions().isEmpty(), "Actions vides si insoluble");
        verifierEgal(1, resEnferme.etatsExplores(), "Exactement 1 etat explore si enferme");

        ResultatResolution resEnfermeLimite1 = new Solveur(1).resoudre(enferme);
        verifierEgal(StatutResolution.AUCUNE_SOLUTION, resEnfermeLimite1.statut(),
                "Solveur(1) doit conclure AUCUNE_SOLUTION quand la file est vide a la limite exacte");
        verifierEgal(1, resEnfermeLimite1.etatsExplores(), "etatsExplores == 1 a la limite exacte");

        // C. Niveau insoluble multi-etats : conclut AUCUNE_SOLUTION a sa limite exacte, LIMITE a limite - 1
        Jeu petitInsoluble = construireJeuDepuisLignes(
                "Petit insoluble",
                1,
                "#######",
                "#R.#PD#",
                "#######");
        // Etats atteignables : (1,1 e=1) -> (1,2 e=0). Exactement 2 etats atteignables !
        ResultatResolution resExact = new Solveur().resoudre(petitInsoluble);
        verifierEgal(StatutResolution.AUCUNE_SOLUTION, resExact.statut(), "Petit insoluble sans solution");
        verifierEgal(2, resExact.etatsExplores(), "Exactement 2 etats atteignables");

        ResultatResolution resLimite1 = new Solveur(1).resoudre(petitInsoluble);
        verifierEgal(StatutResolution.LIMITE, resLimite1.statut(),
                "Solveur(1) doit retourner LIMITE quand la file reste non vide");
        verifierVrai(resLimite1.actions().isEmpty(), "Actions vides en cas de LIMITE");
        verifierEgal(1, resLimite1.etatsExplores(), "etatsExplores == 1 pour Solveur(1)");

        ResultatResolution resLimite2 = new Solveur(2).resoudre(petitInsoluble);
        verifierEgal(StatutResolution.AUCUNE_SOLUTION, resLimite2.statut(),
                "Solveur(2) conclut AUCUNE_SOLUTION quand la recherche se termine exactement a la limite");
        verifierEgal(2, resLimite2.etatsExplores(), "etatsExplores == 2 pour Solveur(2)");

        // D. Niveau soluble : etatsExplores exact (etat gagnant inclus), LIMITE a exact-1, SOLUTION a exact
        // Corridor 1D minimal : R(0,0) P(0,1) D(0,2) avec energieMax=2
        // BFS exact :
        //   d=0: (0,0 e=2) -> depile #1 -> ajoute (0,1 e=1)
        //   d=1: (0,1 e=1) -> depile #2 -> ajoute (0,0 e=0), (0,2 e=0), (0,1 e=1 porteColis)
        //   d=2: (0,0 e=0) -> depile #3 -> rien
        //        (0,2 e=0) -> depile #4 -> rien
        //        (0,1 e=1 porteColis) -> depile #5 -> ajoute (0,0 e=0 porteColis), (0,2 e=0 porteColis)
        //   d=3: (0,0 e=0 porteColis) -> depile #6 -> rien
        //        (0,2 e=0 porteColis) -> depile #7 -> ajoute (0,2 e=0 livres=1) [gagne]
        //   d=4: (0,2 e=0 livres=1) -> depile #8 -> GAGNE !
        Jeu minimal = construireJeuDepuisLignes("Minimal BFS", 2, "RPD");
        ResultatResolution resMinimal = new Solveur().resoudre(minimal);
        verifierSolutionRejouable(minimal, resMinimal, 4);
        int etatsGagnant = resMinimal.etatsExplores();
        verifierEgal(8, etatsGagnant, "Nombre exact d'etats depiles (etat gagnant inclus)");

        ResultatResolution resCoupe = new Solveur(etatsGagnant - 1).resoudre(minimal);
        verifierEgal(StatutResolution.LIMITE, resCoupe.statut(),
                "Limite juste avant l'etat gagnant retourne LIMITE");
        verifierEgal(etatsGagnant - 1, resCoupe.etatsExplores(), "etatsExplores == limite");

        ResultatResolution resPile = new Solveur(etatsGagnant).resoudre(minimal);
        verifierEgal(StatutResolution.SOLUTION, resPile.statut(),
                "Limite exactement egale a l'indice de l'etat gagnant trouve SOLUTION");
        verifierEgal(etatsGagnant, resPile.etatsExplores(), "etatsExplores == limite exacte");

        // E. Le solveur ne mute PAS le Jeu original
        Jeu original = construireJeuDepuisLignes(
                "Immutabilite",
                8,
                "########",
                "#RKXPD.#",
                "########");
        ResultatResolution resOrig = new Solveur().resoudre(original);
        verifierSolutionRejouable(original, resOrig, 8);
        verifierEgal(new Position(1, 1), original.positionRobot(), "Position originale intacte");
        verifierEgal(8, original.energieRobot(), "Energie originale intacte");
        verifierFaux(original.robotPorteColis(), "Inventaire colis original intact");
        verifierEgal(0, original.clesRobot(), "Inventaire cles original intact");
        verifierEgal(0, original.colisLivres(), "Colis livres original intact");
        verifierEgal(ensemblePositions(new Position(1, 4)), original.positionsColisAuSol(),
                "Colis au sol original intact");
        verifierEgal(ensemblePositions(new Position(1, 2)), original.positionsClesAuSol(),
                "Cles au sol original intact");
        verifierVrai(original.positionsPortesOuvertes().isEmpty(), "Portes originales toujours fermees");
        verifierFaux(original.estGagne(), "Original toujours non gagne");
    }

    private static void testerInvariantsEtatSolveur() {
        Position posDepart = new Position(1, 1);
        Set<Position> ensembleValide = ensemblePositions(new Position(1, 2));
        Set<Position> ensembleVide = Collections.emptySet();

        // Cas limite valide : energie == 0, colisLivres == 0, cles == 0
        Set<Position> colisSource = ensemblePositions(new Position(1, 2));
        Set<Position> clesSource = ensemblePositions(new Position(1, 3));
        Set<Position> portesSource = ensemblePositions(new Position(1, 4));
        EtatSolveur etatValide = new EtatSolveur(
                posDepart, 0, false, 0, 0, colisSource, clesSource, portesSource);
        verifierEgal(posDepart, etatValide.positionRobot(), "positionRobot valide");
        verifierEgal(0, etatValide.energie(), "energie == 0 autorisee");
        verifierEgal(0, etatValide.colisLivres(), "colisLivres == 0 autorise");
        verifierEgal(0, etatValide.cles(), "cles == 0 autorisees");

        // Isolation defensive et non-modifiabilite des ensembles d'EtatSolveur
        colisSource.clear();
        clesSource.clear();
        portesSource.clear();
        verifierEgal(ensemblePositions(new Position(1, 2)), etatValide.colisAuSol(),
                "EtatSolveur copie defensivement colisAuSol");
        verifierEgal(ensemblePositions(new Position(1, 3)), etatValide.clesAuSol(),
                "EtatSolveur copie defensivement clesAuSol");
        verifierEgal(ensemblePositions(new Position(1, 4)), etatValide.portesOuvertes(),
                "EtatSolveur copie defensivement portesOuvertes");
        verifierException(UnsupportedOperationException.class,
                () -> etatValide.colisAuSol().add(new Position(0, 0)),
                "EtatSolveur.colisAuSol() doit etre non modifiable");
        verifierException(UnsupportedOperationException.class,
                () -> etatValide.clesAuSol().add(new Position(0, 0)),
                "EtatSolveur.clesAuSol() doit etre non modifiable");
        verifierException(UnsupportedOperationException.class,
                () -> etatValide.portesOuvertes().add(new Position(0, 0)),
                "EtatSolveur.portesOuvertes() doit etre non modifiable");

        // Rejet des compteurs negatifs (IllegalArgumentException)
        verifierException(IllegalArgumentException.class,
                () -> new EtatSolveur(posDepart, -1, false, 0, 0, ensembleValide, ensembleVide, ensembleVide),
                "EtatSolveur doit rejeter energie negative (-1)");
        verifierException(IllegalArgumentException.class,
                () -> new EtatSolveur(
                        posDepart, Integer.MIN_VALUE, false, 0, 0, ensembleValide, ensembleVide, ensembleVide),
                "EtatSolveur doit rejeter energie negative (Integer.MIN_VALUE)");
        verifierException(IllegalArgumentException.class,
                () -> new EtatSolveur(posDepart, 0, false, -1, 0, ensembleValide, ensembleVide, ensembleVide),
                "EtatSolveur doit rejeter colisLivres negatif (-1)");
        verifierException(IllegalArgumentException.class,
                () -> new EtatSolveur(posDepart, 0, false, 0, -1, ensembleValide, ensembleVide, ensembleVide),
                "EtatSolveur doit rejeter cles negatif (-1)");

        // Rejet des elements null dans chacun des trois ensembles (NullPointerException)
        Set<Position> ensembleAvecNullSeul = new HashSet<>();
        ensembleAvecNullSeul.add(null);
        Set<Position> ensembleAvecNullEtPos = new HashSet<>();
        ensembleAvecNullEtPos.add(new Position(0, 1));
        ensembleAvecNullEtPos.add(null);

        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, ensembleAvecNullSeul, ensembleVide, ensembleVide),
                "EtatSolveur doit rejeter un element null dans colisAuSol");
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, ensembleAvecNullEtPos, ensembleVide, ensembleVide),
                "EtatSolveur doit rejeter un element null melange dans colisAuSol");
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, ensembleVide, ensembleAvecNullSeul, ensembleVide),
                "EtatSolveur doit rejeter un element null dans clesAuSol");
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, ensembleVide, ensembleAvecNullEtPos, ensembleVide),
                "EtatSolveur doit rejeter un element null melange dans clesAuSol");
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, ensembleVide, ensembleVide, ensembleAvecNullSeul),
                "EtatSolveur doit rejeter un element null dans portesOuvertes");
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, ensembleVide, ensembleVide, ensembleAvecNullEtPos),
                "EtatSolveur doit rejeter un element null melange dans portesOuvertes");

        // Rejet des references d'ensembles ou de position nulles (NullPointerException)
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(null, 1, false, 0, 0, ensembleVide, ensembleVide, ensembleVide),
                "EtatSolveur doit rejeter positionRobot nulle");
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, null, ensembleVide, ensembleVide),
                "EtatSolveur doit rejeter colisAuSol nul");
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, ensembleVide, null, ensembleVide),
                "EtatSolveur doit rejeter clesAuSol nul");
        verifierException(NullPointerException.class,
                () -> new EtatSolveur(posDepart, 1, false, 0, 0, ensembleVide, ensembleVide, null),
                "EtatSolveur doit rejeter portesOuvertes nul");
        verifierException(NullPointerException.class,
                () -> EtatSolveur.depuisJeu(null),
                "EtatSolveur.depuisJeu(null) doit lever NullPointerException");
    }

    // -------------------------------------------------------------------------
    // 8. Entrees/sorties (ChargeurNiveau, ConstructeurJeu, ConvertisseurAction,
    //    LecteurActions, FormateurJson)
    // -------------------------------------------------------------------------

    private static void testerChargeurNiveauEtConstructeurJeu() throws IOException {
        Path dossierTemp = Files.createTempDirectory("tests_robot_chargeur_");
        try {
            Path valide = dossierTemp.resolve("valide.json");
            Files.writeString(valide,
                    "{\"nom\":\"Test Chargeur\",\"energieMax\":7,\"grille\":[\"#RKX#\",\"#CPD#\"]}",
                    StandardCharsets.UTF_8);
            NiveauData donnees = ChargeurNiveau.charger(valide);
            verifierEgal("Test Chargeur", donnees.nom(), "Nom charge");
            verifierEgal(7, donnees.energieMax(), "energieMax charge");
            verifierEgal(2, donnees.grille().size(), "Nombre de lignes");

            Jeu jeu = ConstructeurJeu.construire(donnees);
            verifierEgal("Test Chargeur", jeu.nomNiveau(), "Nom transmis a Jeu");
            verifierEgal(new Position(0, 1), jeu.positionRobot(), "Position R");
            verifierEgal(7, jeu.energieRobot(), "Energie initiale");
            verifierEgal(ensemblePositions(new Position(1, 2)), jeu.positionsColisAuSol(), "Position P");
            verifierEgal(ensemblePositions(new Position(0, 2)), jeu.positionsClesAuSol(), "Position K");
            verifierVrai(jeu.caseA(new Position(0, 3)) instanceof Porte, "Case X = Porte");
            verifierVrai(jeu.caseA(new Position(1, 1)) instanceof StationRecharge, "Case C = StationRecharge");
            verifierVrai(jeu.caseA(new Position(1, 3)) instanceof ZoneLivraison, "Case D = ZoneLivraison");

            // Cas invalides dans ChargeurNiveau
            verifierException(IllegalArgumentException.class, () -> ChargeurNiveau.charger(null),
                    "Chemin nul rejete");
            String[] contenusInvalides = {
                "",
                "   ",
                "{invalide",
                "{\"nom\":\"A\",\"energieMax\":3,\"grille\":[\"RPD\"]} extra",
                "[]",
                "{\"energieMax\":3,\"grille\":[\"RPD\"]}",
                "{\"nom\":\"   \",\"energieMax\":3,\"grille\":[\"RPD\"]}",
                "{\"nom\":\"A\",\"energieMax\":0,\"grille\":[\"RPD\"]}",
                "{\"nom\":\"A\",\"energieMax\":4.0,\"grille\":[\"RPD\"]}",
                "{\"nom\":\"A\",\"energieMax\":1e2,\"grille\":[\"RPD\"]}",
                "{\"nom\":\"A\",\"energieMax\":2147483648,\"grille\":[\"RPD\"]}",
                "{\"nom\":\"A\",\"energieMax\":3,\"grille\":[]}",
                "{\"nom\":\"A\",\"energieMax\":3,\"grille\":[\"RPD\",\"..\"]}",
                "{\"nom\":\"A\",\"energieMax\":3,\"grille\":[\"RP?\"]}",
                "{\"nom\":\"A\",\"energieMax\":3,\"grille\":[\"RRPD\"]}",
                "{\"nom\":\"A\",\"energieMax\":3,\"grille\":[\".PD\"]}",
                "{\"nom\":\"A\",\"energieMax\":3,\"grille\":[\"R.D\"]}",
                "{\"nom\":\"A\",\"energieMax\":3,\"grille\":[\"RP.\"]}"
            };
            for (int i = 0; i < contenusInvalides.length; i++) {
                Path mauvais = dossierTemp.resolve("invalide_" + i + ".json");
                Files.writeString(mauvais, contenusInvalides[i], StandardCharsets.UTF_8);
                verifierException(IllegalArgumentException.class,
                        () -> ChargeurNiveau.charger(mauvais),
                        "Contenu niveau invalide #" + i + " doit echouer");
            }

            // Cas invalides dans ConstructeurJeu
            verifierException(IllegalArgumentException.class, () -> ConstructeurJeu.construire(null),
                    "NiveauData nul rejete");
            verifierException(IllegalArgumentException.class,
                    () -> ConstructeurJeu.construire(new NiveauData("Bad", 3, Arrays.asList("RPD", ".."))),
                    "Grille non rectangulaire rejetee");
            verifierException(IllegalArgumentException.class,
                    () -> ConstructeurJeu.construire(new NiveauData("Bad", 3, Collections.singletonList("R?D"))),
                    "Symbole inconnu rejete");
            verifierException(IllegalArgumentException.class,
                    () -> ConstructeurJeu.construire(new NiveauData("Bad", 3, Collections.singletonList("RRPD"))),
                    "Deux robots rejetes");
        } finally {
            try (var flux = Files.list(dossierTemp)) {
                List<Path> fichiers = flux.toList();
                for (Path fichier : fichiers) {
                    Files.deleteIfExists(fichier);
                }
            }
            Files.deleteIfExists(dossierTemp);
        }
    }

    private static void testerConvertisseurLecteurEtFormateurJson() throws IOException {
        // Aller-retour des 10 actions canoniques
        String[] nomsCanoniques = {
            "HAUT", "BAS", "GAUCHE", "DROITE",
            "RAMASSER", "DEPOSER",
            "OUVRIR_HAUT", "OUVRIR_BAS", "OUVRIR_GAUCHE", "OUVRIR_DROITE"
        };
        for (String nom : nomsCanoniques) {
            Action action = ConvertisseurAction.depuisNom(nom);
            verifierEgal(nom, ConvertisseurAction.versNom(action), "Aller-retour action " + nom);
        }
        verifierException(IllegalArgumentException.class, () -> ConvertisseurAction.depuisNom(null),
                "Nom nul rejete");
        verifierException(IllegalArgumentException.class, () -> ConvertisseurAction.depuisNom("droite"),
                "Minuscules rejetees");
        verifierException(IllegalArgumentException.class, () -> ConvertisseurAction.depuisNom("DROITE "),
                "Espace final rejete");
        verifierException(IllegalArgumentException.class, () -> ConvertisseurAction.depuisNom("SAUTER"),
                "Action inconnue rejetee");
        verifierException(IllegalArgumentException.class, () -> ConvertisseurAction.versNom(null),
                "Action nulle rejetee");

        // LecteurActions : liste vide et liste complete
        List<Action> vide = LecteurActions.lireDepuisFlux(
                new ByteArrayInputStream("{\"actions\":[]}".getBytes(StandardCharsets.UTF_8)));
        verifierVrai(vide.isEmpty(), "Liste vide acceptee");

        String jsonComplet = "{\"actions\":[\"HAUT\",\"BAS\",\"GAUCHE\",\"DROITE\","
                + "\"RAMASSER\",\"DEPOSER\",\"OUVRIR_HAUT\",\"OUVRIR_BAS\","
                + "\"OUVRIR_GAUCHE\",\"OUVRIR_DROITE\"]}";
        List<Action> complet = LecteurActions.lireDepuisFlux(
                new ByteArrayInputStream(jsonComplet.getBytes(StandardCharsets.UTF_8)));
        verifierEgal(10, complet.size(), "10 actions lues");

        // Cas invalides LecteurActions
        verifierException(IllegalArgumentException.class, () -> LecteurActions.lireDepuisFlux(null),
                "Flux nul rejete");
        String[] fluxInvalides = {
            "",
            "   ",
            "{invalide",
            "{\"actions\":[]} extra",
            "[]",
            "{}",
            "{\"actions\":null}",
            "{\"actions\":\"DROITE\"}",
            "{\"actions\":[123]}",
            "{\"actions\":[null]}",
            "{\"actions\":[\"droite\"]}",
            "{\"actions\":[\"DROITE \"]}",
            "{\"actions\":[\"INCONNUE\"]}"
        };
        for (int i = 0; i < fluxInvalides.length; i++) {
            byte[] octets = fluxInvalides[i].getBytes(StandardCharsets.UTF_8);
            verifierException(IllegalArgumentException.class,
                    () -> LecteurActions.lireDepuisFlux(new ByteArrayInputStream(octets)),
                    "Flux actions invalide #" + i + " doit echouer");
        }

        // FormateurJson
        Jeu jeu = construireJeuDepuisLignes("Format", 6, "######", "#RPD.#", "######");
        String jsonEtat = FormateurJson.formaterEtat(jeu);
        verifierVrai(jsonEtat.contains("\"position\":[1,1]"), "position formatee");
        verifierVrai(jsonEtat.contains("\"energie\":6"), "energie formatee");
        verifierVrai(jsonEtat.contains("\"colisPorte\":false"), "colisPorte formate");
        verifierVrai(jsonEtat.contains("\"colisAuSol\":[[1,2]]"), "colisAuSol formate");
        verifierVrai(jsonEtat.contains("\"colisLivres\":0"), "colisLivres formate");
        verifierVrai(jsonEtat.contains("\"cles\":0"), "cles formate");
        verifierVrai(jsonEtat.contains("\"clesAuSol\":[]"), "clesAuSol formate");
        verifierVrai(jsonEtat.contains("\"portesOuvertes\":[]"), "portesOuvertes formate");
        verifierVrai(jsonEtat.contains("\"gagne\":false"), "gagne formate");

        String jsonRes = FormateurJson.formaterResolution(
                "solution",
                Arrays.asList(new Deplacer(Direction.DROITE), new Ramasser()),
                5);
        verifierVrai(jsonRes.contains("\"statut\":\"solution\""), "statut formate");
        verifierVrai(jsonRes.contains("\"actions\":[\"DROITE\",\"RAMASSER\"]"), "actions formatees");
        verifierVrai(jsonRes.contains("\"etatsExplores\":5"), "etatsExplores formate");

        verifierException(IllegalArgumentException.class, () -> FormateurJson.formaterEtat(null),
                "Jeu nul rejete par FormateurJson");
        verifierException(IllegalArgumentException.class,
                () -> FormateurJson.formaterResolution("", Collections.emptyList(), 1),
                "Statut vide rejete");
        verifierException(IllegalArgumentException.class,
                () -> FormateurJson.formaterResolution("solution", Collections.emptyList(), 0),
                "etatsExplores 0 rejete");
    }

    // -------------------------------------------------------------------------
    // 9. ControleurConsole et VueConsole en memoire
    // -------------------------------------------------------------------------

    private static String executerSessionConsole(Jeu jeu, String commandes) {
        ByteArrayOutputStream tampon = new ByteArrayOutputStream();
        PrintStream sortie = new PrintStream(tampon, true, StandardCharsets.UTF_8);
        BufferedReader entree = new BufferedReader(new StringReader(commandes));
        ControleurConsole controleur = new ControleurConsole(
                jeu, new VueConsole(sortie), new Solveur(), entree);
        controleur.lancer();
        sortie.flush();
        return tampon.toString(StandardCharsets.UTF_8);
    }

    private static void testerControleurEtVueConsole() {
        Jeu niveau1 = construireJeuDepuisLignes("Console 1", 6, "######", "#RPD.#", "######");

        // A. Partie manuelle gagnante
        String sortieGagne = executerSessionConsole(niveau1, "d\nr\nd\np\nquitter\n");
        verifierVrai(sortieGagne.contains("Victoire !"), "Message de victoire affiche en jeu manuel");
        verifierVrai(sortieGagne.contains("À bientôt !"), "Message de sortie affiche");

        // B. Commande inconnue, action impossible, aide, recommencer, resoudre, rejouer, rejouer pas + x
        String scenarioComplet = ""
                + "commande_bidon\n"
                + "z\n"
                + "aide\n"
                + "d\n"
                + "r\n"
                + "recommencer\n"
                + "resoudre\n"
                + "rejouer\n"
                + "rejouer pas\n"
                + "\n"
                + "x\n"
                + "quitter\n";
        String sortieComplete = executerSessionConsole(niveau1, scenarioComplet);
        verifierVrai(sortieComplete.contains("Commande inconnue"), "Commande inconnue signalee");
        verifierVrai(sortieComplete.contains("Action impossible"), "Action impossible signalee");
        verifierVrai(sortieComplete.contains("Commandes disponibles"), "Aide affichee");
        verifierVrai(sortieComplete.contains("Partie réinitialisée"), "Reinitialisation confirmee");
        verifierVrai(sortieComplete.contains("Solution trouvée en 4 actions"), "Resume solveur affiche");
        verifierVrai(sortieComplete.contains("--- Étape 4/4 : DEPOSER ---"), "Rejeu complet affiche");
        verifierVrai(sortieComplete.contains("Rejeu interrompu"), "Interruption de rejouer pas confirmee");
        verifierVrai(sortieComplete.contains("À bientôt !"), "Sortie propre confirmee");

        // C. Fin de flux (EOF) immediate
        String sortieEof = executerSessionConsole(niveau1, "");
        verifierVrai(sortieEof.contains("Fin de l'entrée"), "EOF gere proprement");

        // D. EOF au milieu de rejouer pas
        String sortieEofRejeu = executerSessionConsole(niveau1, "rejouer pas\n");
        verifierVrai(sortieEofRejeu.contains("Fin de l'entrée"), "EOF en cours de rejeu gere proprement");

        // E. Niveau insoluble : resoudre puis rejouer
        Jeu insoluble = construireJeuDepuisLignes("Insoluble", 8, "#######", "#R#P.D#", "#######");
        String sortieInsoluble = executerSessionConsole(insoluble, "resoudre\nrejouer\nquitter\n");
        verifierVrai(sortieInsoluble.contains("Aucune solution trouvée"), "Absence de solution affichee");
        verifierVrai(sortieInsoluble.contains("Aucune solution disponible à rejouer"),
                "Rejeu refuse proprement sur niveau insoluble");

        // F. Rendu VueConsole pour case '@' (colis+cle), porte ouverte 'O' et Case actuelle
        CaseTerrain[][] casesVue = {
            {new Sol(), new Sol(), new Porte(true), new ZoneLivraison()}
        };
        Map<Position, Colis> colisVue = new HashMap<>();
        colisVue.put(new Position(0, 1), new Colis(0));
        Set<Position> clesVue = ensemblePositions(new Position(0, 1));
        Jeu jeuVue = new Jeu("Rendu special",
                new Grille(casesVue, colisVue, clesVue),
                new Robot(new Position(0, 0), 5));
        ByteArrayOutputStream tamponVue = new ByteArrayOutputStream();
        VueConsole vue = new VueConsole(new PrintStream(tamponVue, true, StandardCharsets.UTF_8));
        vue.afficherEtat(jeuVue);
        jeuVue.executer(new Deplacer(Direction.DROITE));
        vue.afficherEtat(jeuVue);
        String rendu = tamponVue.toString(StandardCharsets.UTF_8);
        verifierVrai(rendu.contains("R@OD"), "Symbole @ et porte ouverte O affiches correctement");
        verifierVrai(rendu.contains("Case actuelle : colis au sol, clé au sol"),
                "Description de la case actuelle avec colis et cle au sol");
    }
}
