package vue;

import java.io.PrintStream;
import java.util.List;
import java.util.Objects;
import modele.CaseTerrain;
import modele.Jeu;
import modele.Mur;
import modele.Porte;
import modele.Position;
import modele.Sol;
import modele.StationRecharge;
import modele.ZoneLivraison;

/**
 * Vue console chargée de l'affichage de la grille, de l'état du jeu et des messages utilisateur.
 */
public final class VueConsole {

    private static final String LEGENDE =
            "Légende : R=robot, P=colis, K=clé, @=colis+clé, D=livraison, C=recharge, "
                    + "X=porte fermée, O=porte ouverte, #=mur, .=sol";

    private final PrintStream sortie;

    /**
     * Crée une vue console écrivant sur la sortie standard.
     */
    public VueConsole() {
        this(System.out);
    }

    /**
     * Crée une vue console écrivant sur le flux fourni.
     *
     * @param sortie flux de sortie non nul
     */
    public VueConsole(PrintStream sortie) {
        this.sortie = Objects.requireNonNull(sortie, "Le flux de sortie ne doit pas être nul.");
    }

    /**
     * Affiche le message d'accueil, un rappel minimal et l'état initial du niveau.
     *
     * @param jeu état initial du jeu
     */
    public void afficherBienvenue(Jeu jeu) {
        Objects.requireNonNull(jeu, "Le jeu ne doit pas être nul.");
        sortie.println("=== Robot de livraison : " + jeu.nomNiveau() + " ===");
        sortie.println("Tapez 'aide' pour la liste des commandes, 'quitter' pour sortir.");
        sortie.println();
        afficherEtat(jeu);
    }

    /**
     * Affiche la grille courante, le tableau de bord du robot et la légende.
     *
     * @param jeu état courant du jeu
     */
    public void afficherEtat(Jeu jeu) {
        Objects.requireNonNull(jeu, "Le jeu ne doit pas être nul.");
        afficherGrille(jeu);
        Position positionRobot = jeu.positionRobot();
        sortie.println("Niveau : " + jeu.nomNiveau()
                + " | Position : (" + positionRobot.ligne() + ", " + positionRobot.colonne() + ")");
        sortie.println("Énergie : " + jeu.energieRobot() + "/" + jeu.energieMaxRobot()
                + " | Colis porté : " + (jeu.robotPorteColis() ? "oui" : "non")
                + " | Colis livrés : " + jeu.colisLivres() + "/" + jeu.nombreInitialColis()
                + " | Clés : " + jeu.clesRobot());
        String descriptionCase = descriptionCaseActuelle(jeu);
        if (!descriptionCase.isEmpty()) {
            sortie.println("Case actuelle : " + descriptionCase);
        }
        sortie.println(LEGENDE);
    }

    /**
     * Affiche la liste complète des commandes interactives disponibles.
     */
    public void afficherAide() {
        sortie.println("Commandes disponibles :");
        sortie.println("  Déplacements : z / haut, s / bas, q / gauche, d / droite");
        sortie.println("  Objets       : r / ramasser (colis et/ou clé), p / deposer (sur une zone D)");
        sortie.println("  Portes       : oz / ouvrir_haut / ouvrir haut");
        sortie.println("                 os / ouvrir_bas / ouvrir bas");
        sortie.println("                 oq / ouvrir_gauche / ouvrir gauche");
        sortie.println("                 od / ouvrir_droite / ouvrir droite");
        sortie.println("  Solveur      : resoudre / solve (recherche d'une solution minimale)");
        sortie.println("                 rejouer (rejeu automatique), rejouer pas (rejeu pas à pas)");
        sortie.println("  Partie       : recommencer / reset, aide / ? / help, quitter / exit / x");
    }

    /**
     * Affiche un message d'information sur une ligne.
     *
     * @param message texte non nul à afficher
     */
    public void afficherMessage(String message) {
        Objects.requireNonNull(message, "Le message ne doit pas être nul.");
        sortie.println(message);
    }

    /**
     * Affiche l'invite de commande sans retour à la ligne.
     */
    public void afficherInvite() {
        sortie.print("> ");
        sortie.flush();
    }

    /**
     * Affiche le résumé d'une recherche effectuée par le solveur.
     *
     * @param statutJson    statut textuel de la résolution
     * @param nomsActions   liste ordonnée des noms d'actions de la solution
     * @param etatsExplores nombre d'états explorés par le solveur
     */
    public void afficherResultatResolution(String statutJson, List<String> nomsActions, int etatsExplores) {
        Objects.requireNonNull(statutJson, "Le statut de résolution ne doit pas être nul.");
        Objects.requireNonNull(nomsActions, "La liste des actions ne doit pas être nulle.");
        String resumeEtats = accord(etatsExplores, "état exploré", "états explorés");
        switch (statutJson) {
            case "solution" -> {
                String resumeActions = accord(nomsActions.size(), "action", "actions");
                sortie.println("Solution trouvée en " + resumeActions + " (" + resumeEtats + ").");
                String listeActions = nomsActions.isEmpty() ? "(aucune)" : String.join(", ", nomsActions);
                sortie.println("Actions : " + listeActions);
            }
            case "aucune_solution" ->
                    sortie.println("Aucune solution trouvée (" + resumeEtats + ").");
            case "limite" ->
                    sortie.println("Limite de recherche atteinte avant de conclure (" + resumeEtats + ").");
            default ->
                    sortie.println("Statut de résolution : " + statutJson + " (" + resumeEtats + ").");
        }
    }

    /**
     * Affiche l'en-tête d'une étape de rejeu suivi de l'état correspondant du jeu.
     *
     * @param numeroEtape       numéro courant de l'étape (à partir de 1)
     * @param nombreTotalEtapes nombre total d'étapes de la solution
     * @param nomAction         nom de l'action exécutée à cette étape
     * @param jeu               état du jeu après l'exécution de l'action
     */
    public void afficherEtapeRejeu(int numeroEtape, int nombreTotalEtapes, String nomAction, Jeu jeu) {
        Objects.requireNonNull(nomAction, "Le nom de l'action ne doit pas être nul.");
        Objects.requireNonNull(jeu, "Le jeu ne doit pas être nul.");
        sortie.println("--- Étape " + numeroEtape + "/" + nombreTotalEtapes + " : " + nomAction + " ---");
        afficherEtat(jeu);
    }

    /**
     * Affiche le message de victoire lorsque tous les colis ont été livrés.
     *
     * @param jeu état gagnant du jeu
     */
    public void afficherVictoire(Jeu jeu) {
        Objects.requireNonNull(jeu, "Le jeu ne doit pas être nul.");
        sortie.println("Victoire ! Tous les colis ("
                + jeu.colisLivres() + "/" + jeu.nombreInitialColis() + ") ont été livrés.");
    }

    private void afficherGrille(Jeu jeu) {
        for (int ligne = 0; ligne < jeu.hauteurGrille(); ligne++) {
            StringBuilder ligneTexte = new StringBuilder(jeu.largeurGrille());
            for (int colonne = 0; colonne < jeu.largeurGrille(); colonne++) {
                ligneTexte.append(symboleCase(jeu, new Position(ligne, colonne)));
            }
            sortie.println(ligneTexte);
        }
    }

    private char symboleCase(Jeu jeu, Position position) {
        if (position.equals(jeu.positionRobot())) {
            return 'R';
        }
        boolean aColis = jeu.aColisAuSol(position);
        boolean aCle = jeu.aCleAuSol(position);
        if (aColis && aCle) {
            return '@';
        }
        if (aColis) {
            return 'P';
        }
        if (aCle) {
            return 'K';
        }
        return symboleTerrain(jeu.caseA(position));
    }

    private char symboleTerrain(CaseTerrain caseTerrain) {
        return switch (caseTerrain) {
            case Sol sol -> '.';
            case Mur mur -> '#';
            case ZoneLivraison zone -> 'D';
            case StationRecharge station -> 'C';
            case Porte porte -> porte.estPorteOuverte() ? 'O' : 'X';
        };
    }

    private String descriptionCaseActuelle(Jeu jeu) {
        Position positionRobot = jeu.positionRobot();
        String descriptionTerrain = switch (jeu.caseA(positionRobot)) {
            case ZoneLivraison zone -> "zone de livraison";
            case StationRecharge station -> "station de recharge";
            case Porte porte -> porte.estPorteOuverte() ? "porte ouverte" : "porte fermée";
            case Sol sol -> "";
            case Mur mur -> "";
        };
        StringBuilder details = new StringBuilder();
        ajouterDetail(details, descriptionTerrain);
        if (jeu.aColisAuSol(positionRobot)) {
            ajouterDetail(details, "colis au sol");
        }
        if (jeu.aCleAuSol(positionRobot)) {
            ajouterDetail(details, "clé au sol");
        }
        return details.toString();
    }

    private static void ajouterDetail(StringBuilder details, String texte) {
        if (texte.isEmpty()) {
            return;
        }
        if (details.length() > 0) {
            details.append(", ");
        }
        details.append(texte);
    }

    private static String accord(int quantite, String singulier, String pluriel) {
        return quantite + " " + (quantite <= 1 ? singulier : pluriel);
    }
}
