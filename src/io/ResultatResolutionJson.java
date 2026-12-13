package io;

import java.util.List;

/**
 * Représentation sérialisable en JSON du résultat d'une résolution (mode {@code --solve}).
 *
 * @param statut        statut de la résolution ({@code solution}, {@code aucune_solution},
 *                      {@code limite})
 * @param actions       liste ordonnée des noms d'actions de la solution (ou vide)
 * @param etatsExplores nombre d'états distincts explorés (au moins 1)
 */
public record ResultatResolutionJson(String statut, List<String> actions, int etatsExplores) {

    public ResultatResolutionJson {
        if (statut == null || statut.isBlank()) {
            throw new IllegalArgumentException("Le statut de résolution ne doit pas être vide.");
        }
        if (actions == null) {
            throw new IllegalArgumentException("La liste des actions ne doit pas être nulle.");
        }
        for (String nomAction : actions) {
            if (nomAction == null || nomAction.isBlank()) {
                throw new IllegalArgumentException("Chaque nom d'action doit être non vide.");
            }
        }
        if (etatsExplores < 1) {
            throw new IllegalArgumentException(
                    "Le nombre d'états explorés doit être au moins égal à 1.");
        }
        actions = List.copyOf(actions);
    }
}
