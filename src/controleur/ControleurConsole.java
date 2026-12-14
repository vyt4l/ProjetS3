package controleur;

import io.ActionsJson;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import modele.Action;
import modele.Deplacer;
import modele.Deposer;
import modele.Direction;
import modele.Jeu;
import modele.Ouvrir;
import modele.Ramasser;
import solveur.ResultatResolution;
import solveur.Solveur;
import solveur.StatutResolution;
import vue.VueConsole;

/** Boucle interactive console reliant les saisies clavier au modele, a la vue et au solveur. */
public final class ControleurConsole {

    private final Jeu jeuInitial;
    private Jeu jeuCourant;
    private final VueConsole vue;
    private final Solveur solveur;
    private final BufferedReader entree;
    private ResultatResolution dernierResultat;

    public ControleurConsole(Jeu jeuInitial, VueConsole vue, Solveur solveur, BufferedReader entree) {
        this.jeuInitial = jeuInitial.copieIndependante();
        this.jeuCourant = jeuInitial.copieIndependante();
        this.vue = vue;
        this.solveur = solveur;
        this.entree = entree;
    }

    public void lancer() {
        vue.afficherBienvenue(jeuCourant);
        try {
            while (true) {
                vue.afficherInvite();
                String ligne = entree.readLine();
                if (ligne == null) {
                    vue.afficherMessage("Fin de l'entree.");
                    return;
                }
                String cmd = ligne.trim().toLowerCase();
                if (cmd.isEmpty()) {
                    continue;
                }
                if (!traiterCommande(cmd, ligne.trim())) {
                    return;
                }
            }
        } catch (IOException e) {
            vue.afficherMessage("Erreur de lecture : " + e.getMessage());
        }
    }

    private boolean traiterCommande(String cmd, String saisieBrute) throws IOException {
        switch (cmd) {
            case "quitter", "exit", "x" -> {
                vue.afficherMessage("A bientot !");
                return false;
            }
            case "aide", "?", "help" -> vue.afficherAide();
            case "recommencer", "reset" -> {
                jeuCourant = jeuInitial.copieIndependante();
                vue.afficherMessage("Partie reinitialisee.");
                vue.afficherEtat(jeuCourant);
            }
            case "resoudre", "résoudre", "solve" -> lancerResolution();
            case "rejouer" -> {
                return rejouerSolution(false);
            }
            case "rejouer pas" -> {
                return rejouerSolution(true);
            }
            default -> traiterAction(cmd, saisieBrute);
        }
        return true;
    }

    private void lancerResolution() {
        dernierResultat = solveur.resoudre(jeuInitial);
        vue.afficherResolution(
                dernierResultat.statut().valeurJson(),
                nomsActions(dernierResultat.actions()),
                dernierResultat.etatsExplores());
        if (dernierResultat.statut() == StatutResolution.SOLUTION) {
            vue.afficherMessage("Tapez 'rejouer' ou 'rejouer pas' pour voir la solution.");
        }
    }

    private boolean rejouerSolution(boolean pasAPas) throws IOException {
        if (dernierResultat == null) {
            lancerResolution();
        }
        if (dernierResultat.statut() != StatutResolution.SOLUTION) {
            vue.afficherMessage("Aucune solution a rejouer.");
            return true;
        }
        List<Action> actions = dernierResultat.actions();
        Jeu rejeu = jeuInitial.copieIndependante();
        vue.afficherMessage("Debut du rejeu (" + actions.size() + " action(s)) :");
        vue.afficherEtat(rejeu);
        for (int i = 0; i < actions.size(); i++) {
            Action action = actions.get(i);
            rejeu.executer(action);
            vue.afficherEtapeRejeu(i + 1, actions.size(), ActionsJson.versNom(action), rejeu);
            if (pasAPas && i + 1 < actions.size()) {
                int suite = attendreEtape();
                if (suite != 1) {
                    return suite == 0;
                }
            }
        }
        if (rejeu.estGagne()) {
            vue.afficherVictoire(rejeu);
        }
        return true;
    }

    // Retourne 1 pour continuer, 0 pour interrompre le rejeu, -1 en cas de fin d'entree (EOF).
    private int attendreEtape() throws IOException {
        vue.afficherMessage("Entree pour continuer ('x' pour arreter).");
        String rep = entree.readLine();
        if (rep == null) {
            vue.afficherMessage("Fin de l'entree.");
            return -1;
        }
        String choix = rep.trim().toLowerCase();
        if (choix.equals("x") || choix.equals("quitter") || choix.equals("exit")) {
            vue.afficherMessage("Rejeu interrompu.");
            return 0;
        }
        return 1;
    }

    private void traiterAction(String cmd, String saisieBrute) {
        Optional<Action> actionOpt = interpreterAction(cmd);
        if (actionOpt.isEmpty()) {
            vue.afficherMessage("Commande inconnue : " + saisieBrute + " (tapez 'aide').");
            return;
        }
        boolean ok = jeuCourant.executer(actionOpt.get());
        if (!ok) {
            vue.afficherMessage("Action impossible.");
        }
        vue.afficherEtat(jeuCourant);
        if (ok && jeuCourant.estGagne()) {
            vue.afficherVictoire(jeuCourant);
        }
    }

    private Optional<Action> interpreterAction(String cmd) {
        return switch (cmd) {
            case "z", "haut" -> Optional.of(new Deplacer(Direction.HAUT));
            case "s", "bas" -> Optional.of(new Deplacer(Direction.BAS));
            case "q", "gauche" -> Optional.of(new Deplacer(Direction.GAUCHE));
            case "d", "droite" -> Optional.of(new Deplacer(Direction.DROITE));
            case "r", "ramasser" -> Optional.of(new Ramasser());
            case "p", "deposer", "déposer" -> Optional.of(new Deposer());
            case "oz", "ouvrir_haut", "ouvrir haut" -> Optional.of(new Ouvrir(Direction.HAUT));
            case "os", "ouvrir_bas", "ouvrir bas" -> Optional.of(new Ouvrir(Direction.BAS));
            case "oq", "ouvrir_gauche", "ouvrir gauche" -> Optional.of(new Ouvrir(Direction.GAUCHE));
            case "od", "ouvrir_droite", "ouvrir droite" -> Optional.of(new Ouvrir(Direction.DROITE));
            default -> Optional.empty();
        };
    }

    private List<String> nomsActions(List<Action> actions) {
        List<String> noms = new ArrayList<>();
        for (Action action : actions) {
            noms.add(ActionsJson.versNom(action));
        }
        return noms;
    }
}
