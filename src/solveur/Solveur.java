package solveur;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import modele.Action;
import modele.Deplacer;
import modele.Deposer;
import modele.Direction;
import modele.Jeu;
import modele.Ouvrir;
import modele.Ramasser;

/** Solveur par recherche en largeur (BFS) garantissant un nombre minimal d'actions. */
public final class Solveur {

    public static final int LIMITE_ETATS_DEFAUT = 200_000;

    private static final List<Action> ACTIONS = List.of(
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

    public Solveur() {
        this(LIMITE_ETATS_DEFAUT);
    }

    public Solveur(int limiteEtats) {
        if (limiteEtats < 1) {
            throw new IllegalArgumentException("La limite d'etats doit etre >= 1.");
        }
        this.limiteEtats = limiteEtats;
    }

    public int limiteEtats() {
        return limiteEtats;
    }

    public ResultatResolution resoudre(Jeu jeuInitial) {
        if (jeuInitial == null) {
            throw new IllegalArgumentException("Jeu initial nul.");
        }
        Jeu depart = jeuInitial.copieIndependante();
        EtatSolveur etatDepart = EtatSolveur.depuisJeu(depart);

        ArrayDeque<Noeud> file = new ArrayDeque<>();
        Set<EtatSolveur> visites = new HashSet<>();
        Map<EtatSolveur, Transition> parents = new HashMap<>();

        file.add(new Noeud(etatDepart, depart));
        visites.add(etatDepart);

        int explores = 0;
        while (!file.isEmpty()) {
            if (explores >= limiteEtats) {
                return ResultatResolution.limite(explores);
            }
            Noeud courant = file.poll();
            explores++;
            if (courant.jeu().estGagne()) {
                return ResultatResolution.solution(reconstruireChemin(courant.etat(), parents), explores);
            }
            for (Action action : ACTIONS) {
                Jeu suivant = courant.jeu().copieIndependante();
                if (!suivant.executer(action)) {
                    continue;
                }
                EtatSolveur etatSuivant = EtatSolveur.depuisJeu(suivant);
                if (visites.add(etatSuivant)) {
                    parents.put(etatSuivant, new Transition(courant.etat(), action));
                    file.add(new Noeud(etatSuivant, suivant));
                }
            }
        }
        return ResultatResolution.aucuneSolution(explores);
    }

    private static List<Action> reconstruireChemin(EtatSolveur etatFinal, Map<EtatSolveur, Transition> parents) {
        List<Action> chemin = new ArrayList<>();
        Transition t = parents.get(etatFinal);
        while (t != null) {
            chemin.add(t.action());
            t = parents.get(t.precedent());
        }
        Collections.reverse(chemin);
        return List.copyOf(chemin);
    }

    private record Noeud(EtatSolveur etat, Jeu jeu) {
    }

    private record Transition(EtatSolveur precedent, Action action) {
    }
}
