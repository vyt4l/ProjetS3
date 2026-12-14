import controleur.ControleurConsole;
import io.ActionsJson;
import io.ChargeurNiveau;
import io.FormateurJson;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import modele.Action;
import modele.Jeu;
import solveur.ResultatResolution;
import solveur.Solveur;
import vue.VueConsole;

public class Main {

    public static void main(String[] args) {
        if (!argumentsValides(args)) {
            System.err.println("Utilisation : java -jar robot.jar <niveau.json> [--test|--solve]");
            System.exit(2);
        }
        try {
            Jeu jeu = ChargeurNiveau.chargerJeu(Path.of(args[0]));
            if (args.length == 1) {
                var lecteur = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
                new ControleurConsole(jeu, new VueConsole(), new Solveur(), lecteur).lancer();
            } else if ("--test".equals(args[1])) {
                executerTest(jeu);
            } else {
                executerResolution(jeu);
            }
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("Erreur : " + e.getMessage());
            System.exit(1);
        }
    }

    private static boolean argumentsValides(String[] arguments) {
        if (arguments == null || arguments.length == 0 || arguments.length > 2) {
            return false;
        }
        String premier = arguments[0];
        if (premier.equals("--test") || premier.equals("--solve")
                || premier.equals("--help") || premier.equals("-h")) {
            return false;
        }
        return arguments.length == 1
                || arguments[1].equals("--test")
                || arguments[1].equals("--solve");
    }

    private static void executerTest(Jeu jeu) throws IOException {
        List<Action> actions = ActionsJson.lireDepuisFlux(System.in);
        for (Action action : actions) {
            jeu.executer(action);
        }
        System.out.println(FormateurJson.formaterEtat(jeu));
    }

    private static void executerResolution(Jeu jeu) {
        ResultatResolution resultat = new Solveur().resoudre(jeu);
        System.out.println(FormateurJson.formaterResolution(
                resultat.statut().valeurJson(),
                resultat.actions(),
                resultat.etatsExplores()));
    }
}
