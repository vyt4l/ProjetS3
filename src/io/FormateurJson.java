package io;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import modele.Action;
import modele.Jeu;
import modele.Position;

/** Formatage JSON des sorties des modes --test et --solve. */
public final class FormateurJson {

    private static final Gson GSON = new Gson();

    private FormateurJson() {
    }

    public static String formaterEtat(Jeu jeu) {
        EtatJson etat = new EtatJson(
                versListe(jeu.positionRobot()),
                jeu.energieRobot(),
                jeu.robotPorteColis(),
                versListePositions(jeu.positionsColisAuSol()),
                jeu.colisLivres(),
                jeu.clesRobot(),
                versListePositions(jeu.positionsClesAuSol()),
                versListePositions(jeu.positionsPortesOuvertes()),
                jeu.estGagne());
        return GSON.toJson(etat);
    }

    public static String formaterResolution(String statut, List<Action> actions, int etatsExplores) {
        List<String> noms = new ArrayList<>();
        for (Action action : actions) {
            noms.add(ActionsJson.versNom(action));
        }
        return GSON.toJson(new ResolutionJson(statut, noms, etatsExplores));
    }

    private static List<Integer> versListe(Position pos) {
        return List.of(pos.ligne(), pos.colonne());
    }

    private static List<List<Integer>> versListePositions(Set<Position> positions) {
        List<Position> triees = new ArrayList<>(positions);
        Collections.sort(triees);
        List<List<Integer>> resultat = new ArrayList<>();
        for (Position pos : triees) {
            resultat.add(versListe(pos));
        }
        return resultat;
    }

    private record EtatJson(
            List<Integer> position,
            int energie,
            boolean colisPorte,
            List<List<Integer>> colisAuSol,
            int colisLivres,
            int cles,
            List<List<Integer>> clesAuSol,
            List<List<Integer>> portesOuvertes,
            boolean gagne) {
    }

    private record ResolutionJson(String statut, List<String> actions, int etatsExplores) {
    }
}
