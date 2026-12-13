package controleur;

import io.ConvertisseurAction;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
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

/**
 * Contrôleur interactif en mode console reliant les saisies utilisateur au modèle, à la vue et au solveur.
 */
public final class ControleurConsole {

    private enum SuiteRejeu {
        CONTINUER,
        INTERROMPU,
        FIN_ENTREE
    }

    private final Jeu jeuInitial;
    private Jeu jeuCourant;
    private final VueConsole vue;
    private final Solveur solveur;
    private final BufferedReader entree;
    private ResultatResolution dernierResultat;

    /**
     * Crée un contrôleur console pour une partie donnée.
     *
     * @param jeuInitial état initial du niveau (copié indépendamment)
     * @param vue        vue console chargée de l'affichage
     * @param solveur    solveur de niveaux
     * @param entree     lecteur des commandes saisies par l'utilisateur
     */
    public ControleurConsole(Jeu jeuInitial, VueConsole vue, Solveur solveur, BufferedReader entree) {
        Objects.requireNonNull(jeuInitial, "Le jeu initial ne doit pas être nul.");
        this.vue = Objects.requireNonNull(vue, "La vue console ne doit pas être nulle.");
        this.solveur = Objects.requireNonNull(solveur, "Le solveur ne doit pas être nul.");
        this.entree = Objects.requireNonNull(entree, "Le lecteur d'entrée ne doit pas être nul.");
        this.jeuInitial = jeuInitial.copieIndependante();
        this.jeuCourant = jeuInitial.copieIndependante();
        this.dernierResultat = null;
    }

    /**
     * Lance la boucle interactive jusqu'à la demande de sortie ou la fin du flux d'entrée.
     */
    public void lancer() {
        vue.afficherBienvenue(jeuCourant);
        try {
            boolean enCours = true;
            while (enCours) {
                vue.afficherInvite();
                String ligne = entree.readLine();
                if (ligne == null) {
                    vue.afficherMessage("Fin de l'entrée, arrêt de la partie.");
                    return;
                }
                String commande = normaliserCommande(ligne);
                if (commande.isEmpty()) {
                    continue;
                }
                enCours = traiterCommande(commande, ligne);
            }
        } catch (IOException erreur) {
            String detail = erreur.getMessage();
            String suffixe = (detail != null && !detail.isBlank()) ? " : " + detail : ".";
            vue.afficherMessage("Erreur de lecture de l'entrée" + suffixe);
        }
    }

    private boolean traiterCommande(String commande, String saisieBrute) throws IOException {
        return switch (commande) {
            case "quitter", "exit", "x" -> {
                vue.afficherMessage("À bientôt !");
                yield false;
            }
            case "aide", "?", "help" -> {
                vue.afficherAide();
                yield true;
            }
            case "recommencer", "reset" -> {
                recommencerPartie();
                yield true;
            }
            case "resoudre", "résoudre", "solve" -> {
                lancerResolution();
                yield true;
            }
            case "rejouer" -> rejouerSolution(false);
            case "rejouer pas" -> rejouerSolution(true);
            default -> {
                traiterActionManuelle(commande, saisieBrute);
                yield true;
            }
        };
    }

    private void recommencerPartie() {
        jeuCourant = jeuInitial.copieIndependante();
        vue.afficherMessage("Partie réinitialisée.");
        vue.afficherEtat(jeuCourant);
    }

    private void lancerResolution() {
        dernierResultat = solveur.resoudre(jeuInitial.copieIndependante());
        afficherResumeResolution(dernierResultat);
        if (dernierResultat.statut() == StatutResolution.SOLUTION) {
            vue.afficherMessage("Tapez 'rejouer' ou 'rejouer pas' pour visualiser la solution.");
        }
    }

    private void afficherResumeResolution(ResultatResolution resultat) {
        vue.afficherResultatResolution(
                resultat.statut().valeurJson(),
                convertirNomsActions(resultat.actions()),
                resultat.etatsExplores());
    }

    private boolean rejouerSolution(boolean pasAPas) throws IOException {
        if (dernierResultat == null) {
            dernierResultat = solveur.resoudre(jeuInitial.copieIndependante());
            afficherResumeResolution(dernierResultat);
        }
        if (dernierResultat.statut() != StatutResolution.SOLUTION) {
            vue.afficherMessage("Aucune solution disponible à rejouer.");
            return true;
        }
        List<Action> actions = dernierResultat.actions();
        Jeu jeuRejeu = jeuInitial.copieIndependante();
        String libelleActions = actions.size() + (actions.size() <= 1 ? " action" : " actions");
        vue.afficherMessage("Début du rejeu depuis l'état initial (" + libelleActions + ") :");
        vue.afficherEtat(jeuRejeu);
        return executerEtapesRejeu(jeuRejeu, actions, pasAPas);
    }

    private boolean executerEtapesRejeu(Jeu jeuRejeu, List<Action> actions, boolean pasAPas) throws IOException {
        for (int indice = 0; indice < actions.size(); indice++) {
            Action action = actions.get(indice);
            jeuRejeu.executer(action);
            vue.afficherEtapeRejeu(
                    indice + 1,
                    actions.size(),
                    ConvertisseurAction.versNom(action),
                    jeuRejeu);
            if (pasAPas && indice + 1 < actions.size()) {
                SuiteRejeu suite = attendreEtapeSuivante();
                if (suite == SuiteRejeu.INTERROMPU) {
                    return true;
                }
                if (suite == SuiteRejeu.FIN_ENTREE) {
                    return false;
                }
            }
        }
        if (jeuRejeu.estGagne()) {
            vue.afficherVictoire(jeuRejeu);
        } else {
            vue.afficherMessage("Fin du rejeu.");
        }
        return true;
    }

    private SuiteRejeu attendreEtapeSuivante() throws IOException {
        vue.afficherMessage("Appuyez sur Entrée pour l'étape suivante ('x' ou 'quitter' pour interrompre).");
        String reponse = entree.readLine();
        if (reponse == null) {
            vue.afficherMessage("Fin de l'entrée, arrêt du rejeu.");
            return SuiteRejeu.FIN_ENTREE;
        }
        String choix = normaliserCommande(reponse);
        if ("x".equals(choix) || "quitter".equals(choix) || "exit".equals(choix)) {
            vue.afficherMessage("Rejeu interrompu.");
            return SuiteRejeu.INTERROMPU;
        }
        return SuiteRejeu.CONTINUER;
    }

    private void traiterActionManuelle(String commande, String saisieBrute) {
        Optional<Action> actionOptionnelle = interpreterAction(commande);
        if (actionOptionnelle.isEmpty()) {
            vue.afficherMessage(
                    "Commande inconnue : \"" + saisieBrute.trim() + "\". Tapez 'aide' pour voir les commandes.");
            return;
        }
        boolean reussie = jeuCourant.executer(actionOptionnelle.get());
        if (!reussie) {
            vue.afficherMessage("Action impossible : état inchangé.");
        }
        vue.afficherEtat(jeuCourant);
        if (reussie && jeuCourant.estGagne()) {
            vue.afficherVictoire(jeuCourant);
        }
    }

    private Optional<Action> interpreterAction(String commande) {
        return switch (commande) {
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

    private List<String> convertirNomsActions(List<Action> actions) {
        List<String> noms = new ArrayList<>(actions.size());
        for (Action action : actions) {
            noms.add(ConvertisseurAction.versNom(action));
        }
        return noms;
    }

    private static String normaliserCommande(String ligne) {
        return ligne.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
