import controleur.ControleurConsole;
import io.ChargeurNiveau;
import io.ConstructeurJeu;
import io.FormateurJson;
import io.LecteurActions;
import io.NiveauData;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import modele.Action;
import modele.Jeu;
import solveur.ResultatResolution;
import solveur.Solveur;
import vue.VueConsole;

/**
 * Point d'entrée en ligne de commande du jeu Robot de livraison.
 */
public final class Main {

    private enum ModeExecution {
        INTERACTIF,
        TEST,
        RESOLUTION
    }

    private Main() {
    }

    /**
     * Analyse les arguments de la ligne de commande et exécute le mode demandé.
     *
     * @param args arguments de la ligne de commande
     */
    public static void main(String[] args) {
        Optional<ModeExecution> modeOptionnel = determinerMode(args);
        if (modeOptionnel.isEmpty()) {
            afficherUtilisation();
            System.exit(2);
            return;
        }
        try {
            Path fichierNiveau = Path.of(args[0]);
            NiveauData donnees = ChargeurNiveau.charger(fichierNiveau);
            Jeu jeu = ConstructeurJeu.construire(donnees);
            switch (modeOptionnel.get()) {
                case INTERACTIF -> executerModeInteractif(jeu);
                case TEST -> executerModeTest(jeu);
                case RESOLUTION -> executerModeResolution(jeu);
            }
        } catch (IOException | IllegalArgumentException erreur) {
            String message = erreur.getMessage();
            String texte = (message != null && !message.isBlank()) ? message : "échec d'exécution.";
            System.err.println("Erreur : " + texte);
            System.exit(1);
        }
    }

    private static Optional<ModeExecution> determinerMode(String[] arguments) {
        if (arguments == null || arguments.length == 0 || arguments.length > 2) {
            return Optional.empty();
        }
        if (estOptionCommande(arguments[0])) {
            return Optional.empty();
        }
        if (arguments.length == 1) {
            return Optional.of(ModeExecution.INTERACTIF);
        }
        if ("--test".equals(arguments[1])) {
            return Optional.of(ModeExecution.TEST);
        }
        if ("--solve".equals(arguments[1])) {
            return Optional.of(ModeExecution.RESOLUTION);
        }
        return Optional.empty();
    }

    private static boolean estOptionCommande(String argument) {
        return "--test".equals(argument)
                || "--solve".equals(argument)
                || "--help".equals(argument)
                || "-h".equals(argument);
    }

    private static void executerModeInteractif(Jeu jeu) {
        BufferedReader lecteur = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        ControleurConsole controleur = new ControleurConsole(jeu, new VueConsole(), new Solveur(), lecteur);
        controleur.lancer();
    }

    private static void executerModeTest(Jeu jeu) throws IOException {
        List<Action> actions = LecteurActions.lireDepuisFlux(System.in);
        for (Action action : actions) {
            jeu.executer(action);
        }
        System.out.println(FormateurJson.formaterEtat(jeu));
    }

    private static void executerModeResolution(Jeu jeu) {
        ResultatResolution resultat = new Solveur().resoudre(jeu);
        System.out.println(FormateurJson.formaterResolution(
                resultat.statut().valeurJson(),
                resultat.actions(),
                resultat.etatsExplores()));
    }

    private static void afficherUtilisation() {
        System.err.println("Utilisation :");
        System.err.println("  java -jar robot.jar <fichier_niveau>");
        System.err.println("  java -jar robot.jar <fichier_niveau> --test");
        System.err.println("  java -jar robot.jar <fichier_niveau> --solve");
    }
}
