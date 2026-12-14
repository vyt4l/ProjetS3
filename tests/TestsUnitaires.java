import io.ActionsJson;
import io.ChargeurNiveau;
import io.FormateurJson;
import io.NiveauData;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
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

public class TestsUnitaires {

    private static int reussis = 0;

    public static void main(String[] args) throws Exception {
        lancer("Deplacement, murs, hors limites et energie", TestsUnitaires::testerDeplacementEtEnergie);
        lancer("Station de recharge (energie 1 vs 0 et visites multiples)", TestsUnitaires::testerRecharge);
        lancer("Actions gratuites a energie 0 (ramasser, deposer, ouvrir)", TestsUnitaires::testerActionsEnergieZero);
        lancer("Ramassage simultane colis + cle (mains vides et pleines)", TestsUnitaires::testerRamassageSimultane);
        lancer("Livraisons multiples sur meme D et depots invalides", TestsUnitaires::testerLivraison);
        lancer("Ouverture de portes et cas limites", TestsUnitaires::testerPortes);
        lancer("Encapsulation, copie independante et invariants", TestsUnitaires::testerEncapsulationEtInvariants);
        lancer("Solveur BFS : optimalite, limites et etatsExplores", TestsUnitaires::testerSolveur);
        lancer("ChargeurNiveau, ActionsJson et FormateurJson", TestsUnitaires::testerIo);
        System.out.println("Tests unitaires OK : " + reussis + "/9");
    }

    private static void testerDeplacementEtEnergie() {
        Jeu jeu = jeuDepuis("Sans bord", 2, "R#.", "P.D");
        verifier(!jeu.executer(new Deplacer(Direction.HAUT)), "Sortie haut refusee");
        verifier(!jeu.executer(new Deplacer(Direction.GAUCHE)), "Sortie gauche refusee");
        verifier(!jeu.executer(new Deplacer(Direction.DROITE)), "Mur bloque");
        verifierEgal(2, jeu.energieRobot(), "Aucune energie depensee apres echec");

        verifier(jeu.executer(new Deplacer(Direction.BAS)), "Passage sur colis autorise");
        verifier(jeu.executer(new Deplacer(Direction.DROITE)), "Second pas vers (1,1)");
        verifierEgal(0, jeu.energieRobot(), "Energie tombee a 0");
        verifier(!jeu.executer(new Deplacer(Direction.DROITE)), "Deplacement impossible a energie 0");
    }

    private static void testerRecharge() {
        Jeu jeu = jeuDepuis("Recharge", 2, "#R.CPD#");
        verifier(jeu.executer(new Deplacer(Direction.DROITE)), "Pas 1 -> energie 1");
        verifier(jeu.executer(new Deplacer(Direction.DROITE)), "Entree sur C a energie 1 -> 0 -> 2");
        verifierEgal(2, jeu.energieRobot(), "Energie rechargee a energieMax");
        verifier(jeu.executer(new Deplacer(Direction.GAUCHE)), "Retour gauche -> energie 1");
        verifier(jeu.executer(new Deplacer(Direction.DROITE)), "Seconde visite de C");
        verifierEgal(2, jeu.energieRobot(), "Seconde recharge OK");

        Jeu bloque = jeuDepuis("C a energie 0", 1, "#R.CPD#");
        verifier(bloque.executer(new Deplacer(Direction.DROITE)), "Arrive devant C avec energie 0");
        verifier(!bloque.executer(new Deplacer(Direction.DROITE)), "Impossible d'entrer sur C a energie 0");
        verifierEgal(0, bloque.energieRobot(), "Energie reste 0");
    }

    private static void testerActionsEnergieZero() {
        CaseTerrain[][] cases = {{new Sol(), new Sol(), new Porte(), new ZoneLivraison()}};
        Map<Position, Colis> colis = new HashMap<>();
        colis.put(new Position(0, 1), new Colis(0));
        Set<Position> cles = new HashSet<>();
        cles.add(new Position(0, 1));
        Jeu jeu = new Jeu("Zero energie", new Grille(cases, colis, cles), new Robot(new Position(0, 0), 1));

        verifier(jeu.executer(new Deplacer(Direction.DROITE)), "Avance sur (0,1), energie -> 0");
        verifierEgal(0, jeu.energieRobot(), "Energie 0");
        verifier(jeu.executer(new Ramasser()), "Ramasser reussit a energie 0");
        verifier(jeu.robotPorteColis() && jeu.clesRobot() == 1, "Colis + cle ramasses");
        verifier(jeu.executer(new Ouvrir(Direction.DROITE)), "Ouvrir reussit a energie 0");
        verifier(jeu.positionsPortesOuvertes().contains(new Position(0, 2)), "Porte ouverte");

        Jeu depot = jeuDepuis("Depot zero", 2, "#RPD#");
        depot.executer(new Deplacer(Direction.DROITE));
        depot.executer(new Ramasser());
        depot.executer(new Deplacer(Direction.DROITE));
        verifierEgal(0, depot.energieRobot(), "Arrive sur D a energie 0");
        verifier(depot.executer(new Deposer()), "Deposer reussit a energie 0");
        verifier(depot.estGagne(), "Victoire atteinte a energie 0");
    }

    private static void testerRamassageSimultane() {
        CaseTerrain[][] cases = {{new Sol(), new Sol(), new Sol(), new ZoneLivraison()}};
        Map<Position, Colis> colis = new HashMap<>();
        colis.put(new Position(0, 1), new Colis(0));
        colis.put(new Position(0, 2), new Colis(1));
        Set<Position> cles = new HashSet<>();
        cles.add(new Position(0, 1));
        cles.add(new Position(0, 2));
        Jeu jeu = new Jeu("Simultane", new Grille(cases, colis, cles), new Robot(new Position(0, 0), 10));

        verifier(!jeu.executer(new Ramasser()), "Ramasser sur case vide echoue");
        jeu.executer(new Deplacer(Direction.DROITE));
        verifier(jeu.executer(new Ramasser()), "Mains vides : prend colis + cle");
        verifier(jeu.robotPorteColis() && jeu.clesRobot() == 1, "Porte 1 colis et 1 cle");
        verifier(!jeu.aColisAuSol(new Position(0, 1)) && !jeu.aCleAuSol(new Position(0, 1)), "Case (0,1) videe");

        jeu.executer(new Deplacer(Direction.DROITE));
        verifier(jeu.executer(new Ramasser()), "Mains pleines : prend uniquement la cle");
        verifierEgal(2, jeu.clesRobot(), "Cles illimitees (2)");
        verifier(jeu.aColisAuSol(new Position(0, 2)), "Le second colis reste au sol");
        verifier(!jeu.aCleAuSol(new Position(0, 2)), "La cle a ete prise");
        verifier(!jeu.executer(new Ramasser()), "Nouveau ramassage avec mains pleines echoue");
    }

    private static void testerLivraison() {
        Jeu jeu = jeuDepuis("Deux colis", 15, "#RPPD#");
        verifier(!jeu.executer(new Deposer()), "Depot sans colis echoue");
        jeu.executer(new Deplacer(Direction.DROITE));
        jeu.executer(new Ramasser());
        verifier(!jeu.executer(new Deposer()), "Depot sur Sol echoue");
        jeu.executer(new Deplacer(Direction.DROITE));
        jeu.executer(new Deplacer(Direction.DROITE));
        verifier(jeu.executer(new Deposer()), "Livraison colis 1");
        verifier(!jeu.estGagne() && jeu.colisLivres() == 1, "Pas encore gagne (1/2)");

        jeu.executer(new Deplacer(Direction.GAUCHE));
        jeu.executer(new Ramasser());
        jeu.executer(new Deplacer(Direction.DROITE));
        verifier(jeu.executer(new Deposer()), "Livraison colis 2 sur la meme zone D");
        verifier(jeu.estGagne() && jeu.colisLivres() == 2, "Partie gagnee (2/2)");
    }

    private static void testerPortes() {
        Jeu jeu = jeuDepuis("Porte", 10, "#RKXPD#");
        jeu.executer(new Deplacer(Direction.DROITE));
        verifier(!jeu.executer(new Ouvrir(Direction.DROITE)), "Sans cle, ouverture impossible");
        jeu.executer(new Ramasser());
        verifier(!jeu.executer(new Ouvrir(Direction.HAUT)), "Ouvrir mur echoue sans depenser de cle");
        verifier(!jeu.executer(new Ouvrir(Direction.GAUCHE)), "Ouvrir sol echoue sans depenser de cle");
        verifierEgal(1, jeu.clesRobot(), "Cle intacte apres echecs");
        verifier(jeu.executer(new Ouvrir(Direction.DROITE)), "Ouverture porte reussie");
        verifierEgal(0, jeu.clesRobot(), "Cle consommee");
        verifier(jeu.caseA(new Position(0, 3)).estFranchissable(), "Porte devenue franchissable");

        // Porte deja ouverte avec cle disponible -> echec sans consommer la cle
        Jeu deuxCles = jeuDepuis("Deux cles", 10, "#RKKXPD#");
        deuxCles.executer(new Deplacer(Direction.DROITE));
        deuxCles.executer(new Ramasser());
        deuxCles.executer(new Deplacer(Direction.DROITE));
        deuxCles.executer(new Ramasser());
        verifier(deuxCles.executer(new Ouvrir(Direction.DROITE)), "Premiere ouverture");
        verifier(!deuxCles.executer(new Ouvrir(Direction.DROITE)), "Re-ouvrir porte ouverte echoue");
        verifierEgal(1, deuxCles.clesRobot(), "Seconde cle preservee");
    }

    private static void testerEncapsulationEtInvariants() {
        Porte porte = new Porte();
        CaseTerrain[][] cases = {{new Sol(), porte, new ZoneLivraison()}};
        Map<Position, Colis> colis = new HashMap<>();
        colis.put(new Position(0, 0), new Colis(0));
        Grille grille = new Grille(cases, colis, Collections.emptySet());

        // Ouvrir la porte source ou la porte retournee par caseA ne doit pas muter Grille
        porte.ouvrir();
        verifier(!grille.caseA(new Position(0, 1)).estPorteOuverte(), "Copie defensive dans constructeur Grille");
        grille.caseA(new Position(0, 1)).ouvrir();
        verifier(!grille.caseA(new Position(0, 1)).estPorteOuverte(), "Grille.caseA renvoie une copie");

        // Jeu sans ZoneLivraison refuse
        CaseTerrain[][] sansD = {{new Sol(), new Sol()}};
        Grille grilleSansD = new Grille(sansD, colis, Collections.emptySet());
        verifier(!grilleSansD.aZoneLivraison(), "aZoneLivraison faux sans D");
        verifierException(IllegalArgumentException.class,
                () -> new Jeu("Sans D", grilleSansD, new Robot(new Position(0, 0), 5)),
                "Jeu sans D refuse");

        // Isolation de copieIndependante et vues non modifiables
        Jeu original = jeuDepuis("Copie", 8, "#RKXPD#");
        Jeu branche = original.copieIndependante();
        branche.executer(new Deplacer(Direction.DROITE));
        branche.executer(new Ramasser());
        branche.executer(new Ouvrir(Direction.DROITE));
        verifierEgal(new Position(0, 1), original.positionRobot(), "Position originale intacte");
        verifierEgal(0, original.clesRobot(), "Cles originales intactes");
        verifier(original.positionsPortesOuvertes().isEmpty(), "Portes originales intactes");
        verifierException(UnsupportedOperationException.class,
                () -> original.positionsColisAuSol().clear(),
                "Ensemble colis non modifiable");

        // Invariants d'EtatSolveur
        Set<Position> avecNull = new HashSet<>();
        avecNull.add(null);
        Set<Position> vide = Collections.emptySet();
        verifierException(IllegalArgumentException.class,
                () -> new EtatSolveur(new Position(0, 0), -1, false, 0, 0, vide, vide, vide),
                "Energie negative refusee dans EtatSolveur");
        verifierException(IllegalArgumentException.class,
                () -> new EtatSolveur(new Position(0, 0), 1, false, 0, 0, avecNull, vide, vide),
                "Position nulle refusee dans EtatSolveur");
    }

    private static void testerSolveur() {
        Solveur solveur = new Solveur();

        // Optimalite et non-mutation de l'original
        Jeu simple = jeuDepuis("Simple", 6, "######", "#RPD.#", "######");
        ResultatResolution res = solveur.resoudre(simple);
        verifierEgal(StatutResolution.SOLUTION, res.statut(), "Niveau simple resolu");
        verifierEgal(4, res.actions().size(), "Longueur optimale = 4");
        verifier(res.etatsExplores() >= 1, "etatsExplores >= 1");
        verifierEgal(new Position(1, 1), simple.positionRobot(), "Jeu initial non modifie par le solveur");

        // Niveau bloque (0 coup possible) -> aucune_solution, etatsExplores == 1
        Jeu bloque = jeuDepuis("Bloque", 8, "#######", "#R#P.D#", "#######");
        ResultatResolution resBloque = new Solveur(1).resoudre(bloque);
        verifierEgal(StatutResolution.AUCUNE_SOLUTION, resBloque.statut(), "Bloque conclut aucune_solution");
        verifierEgal(1, resBloque.etatsExplores(), "Bloque explore exactement 1 etat");

        // Limite atteinte sur niveau non conclu
        ResultatResolution resLim = new Solveur(2).resoudre(simple);
        verifierEgal(StatutResolution.LIMITE, resLim.statut(), "Limite atteinte avec plafond 2");
        verifierEgal(2, resLim.etatsExplores(), "etatsExplores == limite");
        verifier(resLim.actions().isEmpty(), "Liste d'actions vide pour limite");
    }

    private static void testerIo() throws Exception {
        for (String nom : List.of("HAUT", "BAS", "GAUCHE", "DROITE", "RAMASSER", "DEPOSER",
                "OUVRIR_HAUT", "OUVRIR_BAS", "OUVRIR_GAUCHE", "OUVRIR_DROITE")) {
            verifierEgal(nom, ActionsJson.versNom(ActionsJson.depuisNom(nom)), "Aller-retour " + nom);
        }
        verifierException(IllegalArgumentException.class,
                () -> ActionsJson.depuisNom("droite"), "Casse stricte sur actions");

        ByteArrayInputStream flux = new ByteArrayInputStream(
                "{\"actions\":[\"DROITE\",\"RAMASSER\"]}".getBytes(StandardCharsets.UTF_8));
        List<Action> lues = ActionsJson.lireDepuisFlux(flux);
        verifierEgal(2, lues.size(), "2 actions lues depuis flux");

        Jeu jeu = ChargeurNiveau.construireJeu(new NiveauData("Test", 6, List.of("######", "#RPD.#", "######")));
        jeu.executer(new Deplacer(Direction.DROITE));
        jeu.executer(new Ramasser());
        jeu.executer(new Deplacer(Direction.DROITE));
        jeu.executer(new Deposer());
        String json = FormateurJson.formaterEtat(jeu);
        verifierEgal(
                "{\"position\":[1,3],\"energie\":4,\"colisPorte\":false,\"colisAuSol\":[],"
                        + "\"colisLivres\":1,\"cles\":0,\"clesAuSol\":[],\"portesOuvertes\":[],\"gagne\":true}",
                json, "JSON d'etat exactement conforme");
    }

    private static Jeu jeuDepuis(String nom, int energieMax, String... lignes) {
        return ChargeurNiveau.construireJeu(new NiveauData(nom, energieMax, List.of(lignes)));
    }

    private static void lancer(String nom, TestAction test) throws Exception {
        test.executer();
        reussis++;
        System.out.println("  [OK] " + nom);
    }

    private static void verifier(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Echec : " + message);
        }
    }

    private static void verifierEgal(Object attendu, Object obtenu, String message) {
        if (attendu == null ? obtenu != null : !attendu.equals(obtenu)) {
            throw new AssertionError("Echec (" + message + ") : attendu=" + attendu + ", obtenu=" + obtenu);
        }
    }

    private static void verifierException(Class<? extends Throwable> type, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("Mauvaise exception (" + message + ") : " + t);
        }
        throw new AssertionError("Exception attendue non levee : " + message);
    }

    @FunctionalInterface
    private interface TestAction {
        void executer() throws Exception;
    }
}
