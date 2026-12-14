package solveur;

import java.util.List;
import modele.Action;

public record ResultatResolution(StatutResolution statut, List<Action> actions, int etatsExplores) {
    public ResultatResolution {
        if (statut == null || actions == null || etatsExplores < 1) {
            throw new IllegalArgumentException("Resultat de resolution invalide.");
        }
        actions = List.copyOf(actions);
    }

    public static ResultatResolution solution(List<Action> actions, int etatsExplores) {
        return new ResultatResolution(StatutResolution.SOLUTION, actions, etatsExplores);
    }

    public static ResultatResolution aucuneSolution(int etatsExplores) {
        return new ResultatResolution(StatutResolution.AUCUNE_SOLUTION, List.of(), etatsExplores);
    }

    public static ResultatResolution limite(int etatsExplores) {
        return new ResultatResolution(StatutResolution.LIMITE, List.of(), etatsExplores);
    }
}
