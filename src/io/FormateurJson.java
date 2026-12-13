package io;

import com.google.gson.Gson;
import java.util.List;
import java.util.Set;
import modele.Action;
import modele.Jeu;
import modele.Position;

/**
 * Sérialisation JSON des sorties conformes au contrat pour les modes {@code --test} et
 * {@code --solve}.
 */
public final class FormateurJson {

    private static final Gson GSON = new Gson();

    private FormateurJson() {
    }

    /**
     * Sérialise l'état complet d'une partie en un objet JSON conforme au mode {@code --test}.
     *
     * @param jeu partie dont l'état doit être formaté
     * @return chaîne JSON représentant l'état complet du jeu
     * @throws IllegalArgumentException si la partie est nulle
     */
    public static String formaterEtat(Jeu jeu) {
        if (jeu == null) {
            throw new IllegalArgumentException("La partie ne doit pas être nulle.");
        }
        EtatJeuJson etat = new EtatJeuJson(
                convertirPosition(jeu.positionRobot()),
                jeu.energieRobot(),
                jeu.robotPorteColis(),
                convertirPositionsTriees(jeu.positionsColisAuSol()),
                jeu.colisLivres(),
                jeu.clesRobot(),
                convertirPositionsTriees(jeu.positionsClesAuSol()),
                convertirPositionsTriees(jeu.positionsPortesOuvertes()),
                jeu.estGagne());
        return GSON.toJson(etat);
    }

    /**
     * Sérialise le résultat d'une recherche en un objet JSON conforme au mode {@code --solve}.
     *
     * @param statut        statut de la résolution (non vide)
     * @param actions       liste des actions de la solution (peut être vide)
     * @param etatsExplores nombre d'états distincts explorés (au moins 1)
     * @return chaîne JSON représentant le résultat de résolution
     * @throws IllegalArgumentException si un paramètre est invalide
     */
    public static String formaterResolution(
            String statut, List<Action> actions, int etatsExplores) {
        if (statut == null || statut.isBlank()) {
            throw new IllegalArgumentException("Le statut de résolution ne doit pas être vide.");
        }
        if (actions == null) {
            throw new IllegalArgumentException("La liste des actions ne doit pas être nulle.");
        }
        if (etatsExplores < 1) {
            throw new IllegalArgumentException(
                    "Le nombre d'états explorés doit être au moins égal à 1.");
        }
        List<String> nomsActions = actions.stream()
                .map(ConvertisseurAction::versNom)
                .toList();
        ResultatResolutionJson resultat = new ResultatResolutionJson(
                statut, nomsActions, etatsExplores);
        return GSON.toJson(resultat);
    }

    private static List<Integer> convertirPosition(Position position) {
        return List.of(position.ligne(), position.colonne());
    }

    private static List<List<Integer>> convertirPositionsTriees(Set<Position> positions) {
        return positions.stream()
                .sorted(Position::compareTo)
                .map(FormateurJson::convertirPosition)
                .toList();
    }
}
