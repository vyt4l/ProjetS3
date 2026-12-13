package solveur;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import modele.Action;
import modele.Deplacer;
import modele.Deposer;
import modele.Direction;
import modele.Jeu;
import modele.Ouvrir;
import modele.Ramasser;

/**
 * Solveur par recherche en largeur (BFS) garantissant une suite minimale d'actions.
 */
public final class Solveur {

    /**
     * Limite par défaut du nombre d'états distincts explorés lors d'une recherche.
     */
    public static final int LIMITE_ETATS_DEFAUT = 200_000;

    private static final List<Action> ACTIONS_POSSIBLES = List.of(
            new Deplacer(Direction.HAUT),
            new Deplacer(Direction.BAS),
            new Deplacer(Direction.GAUCHE),
            new Deplacer(Direction.DROITE),
            new Ramasser(),
            new Deposer(),
            new Ouvrir(Direction.HAUT),
            new Ouvrir(Direction.BAS),
            new Ouvrir(Direction.GAUCHE),
            new Ouvrir(Direction.DROITE));

    private final int limiteEtats;

    /**
     * Crée un solveur utilisant la limite d'états par défaut.
     */
    public Solveur() {
        this(LIMITE_ETATS_DEFAUT);
    }

    /**
     * Crée un solveur borné par un nombre maximal d'états distincts explorés.
     *
     * @param limiteEtats limite maximale d'états explorés, supérieure ou égale à 1
     */
    public Solveur(int limiteEtats) {
        if (limiteEtats < 1) {
            throw new IllegalArgumentException(
                    "La limite d'états explorés doit être supérieure ou égale à 1.");
        }
        this.limiteEtats = limiteEtats;
    }

    /**
     * Retourne la limite maximale d'états explorés configurée pour ce solveur.
     *
     * @return limite d'états explorés
     */
    public int limiteEtats() {
        return limiteEtats;
    }

    /**
     * Recherche une suite minimale d'actions permettant de gagner la partie sans modifier l'original.
     *
     * @param jeuInitial état initial de la partie (non modifié)
     * @return résultat contenant le statut, la suite optimale d'actions et le nombre d'états explorés
     */
    public ResultatResolution resoudre(Jeu jeuInitial) {
        Objects.requireNonNull(jeuInitial, "Le jeu initial ne doit pas être nul.");
        Jeu depart = jeuInitial.copieIndependante();
        EtatSolveur etatInitial = EtatSolveur.depuisJeu(depart);

        ArrayDeque<NoeudFile> file = new ArrayDeque<>();
        Set<EtatSolveur> visites = new HashSet<>();
        Map<EtatSolveur, Transition> predecesseurs = new HashMap<>();

        file.add(new NoeudFile(etatInitial, depart));
        visites.add(etatInitial);

        int etatsExplores = 0;
        while (!file.isEmpty()) {
            if (etatsExplores >= limiteEtats) {
                return ResultatResolution.limite(etatsExplores);
            }
            NoeudFile courant = file.poll();
            etatsExplores++;
            if (courant.jeu().estGagne()) {
                List<Action> chemin = reconstruireChemin(courant.etat(), predecesseurs);
                return ResultatResolution.solution(chemin, etatsExplores);
            }
            explorerVoisins(courant, file, visites, predecesseurs);
        }
        return ResultatResolution.aucuneSolution(etatsExplores);
    }

    private static void explorerVoisins(
            NoeudFile courant,
            ArrayDeque<NoeudFile> file,
            Set<EtatSolveur> visites,
            Map<EtatSolveur, Transition> predecesseurs) {
        for (Action action : ACTIONS_POSSIBLES) {
            Jeu suivant = courant.jeu().copieIndependante();
            if (!suivant.executer(action)) {
                continue;
            }
            EtatSolveur etatSuivant = EtatSolveur.depuisJeu(suivant);
            if (visites.add(etatSuivant)) {
                predecesseurs.put(etatSuivant, new Transition(courant.etat(), action));
                file.add(new NoeudFile(etatSuivant, suivant));
            }
        }
    }

    private static List<Action> reconstruireChemin(
            EtatSolveur etatFinal,
            Map<EtatSolveur, Transition> predecesseurs) {
        List<Action> chemin = new ArrayList<>();
        Transition transition = predecesseurs.get(etatFinal);
        while (transition != null) {
            chemin.add(transition.action());
            transition = predecesseurs.get(transition.precedent());
        }
        Collections.reverse(chemin);
        return List.copyOf(chemin);
    }

    private record NoeudFile(EtatSolveur etat, Jeu jeu) {
    }

    private record Transition(EtatSolveur precedent, Action action) {
    }
}
