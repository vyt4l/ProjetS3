package solveur;

import java.util.List;
import java.util.Objects;
import modele.Action;

/**
 * Encapsule le résultat immuable d'une exécution du solveur.
 *
 * @param statut        statut final de la recherche
 * @param actions       suite minimale d'actions trouvée, ou liste vide hors solution
 * @param etatsExplores nombre exact d'états distincts dépilés lors de la recherche (au moins 1)
 */
public record ResultatResolution(StatutResolution statut, List<Action> actions, int etatsExplores) {

    public ResultatResolution {
        Objects.requireNonNull(statut, "Le statut de résolution ne doit pas être nul.");
        Objects.requireNonNull(actions, "La liste d'actions ne doit pas être nulle.");
        if (etatsExplores < 1) {
            throw new IllegalArgumentException(
                    "Le nombre d'états explorés doit être supérieur ou égal à 1.");
        }
        actions = List.copyOf(actions);
    }

    /**
     * Crée un résultat indiquant qu'une solution optimale a été trouvée.
     *
     * @param actions       suite d'actions menant à la victoire
     * @param etatsExplores nombre d'états distincts explorés (état gagnant inclus)
     * @return résultat de statut {@link StatutResolution#SOLUTION}
     */
    public static ResultatResolution solution(List<Action> actions, int etatsExplores) {
        return new ResultatResolution(StatutResolution.SOLUTION, actions, etatsExplores);
    }

    /**
     * Crée un résultat indiquant que l'espace d'états a été épuisé sans trouver de solution.
     *
     * @param etatsExplores nombre total d'états distincts explorés
     * @return résultat de statut {@link StatutResolution#AUCUNE_SOLUTION}
     */
    public static ResultatResolution aucuneSolution(int etatsExplores) {
        return new ResultatResolution(StatutResolution.AUCUNE_SOLUTION, List.of(), etatsExplores);
    }

    /**
     * Crée un résultat indiquant que la limite maximale d'états explorés a été atteinte.
     *
     * @param etatsExplores nombre d'états explorés au moment de l'arrêt
     * @return résultat de statut {@link StatutResolution#LIMITE}
     */
    public static ResultatResolution limite(int etatsExplores) {
        return new ResultatResolution(StatutResolution.LIMITE, List.of(), etatsExplores);
    }
}
