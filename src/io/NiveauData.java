package io;

import java.util.List;

/**
 * Représentation brute d'un niveau lu depuis un fichier JSON, indépendante du modèle de jeu.
 *
 * @param nom        nom non vide du niveau
 * @param energieMax énergie initiale et maximale strictement positive
 * @param grille     lignes de caractères constituant la grille du niveau
 */
public record NiveauData(String nom, int energieMax, List<String> grille) {

    public NiveauData {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du niveau ne doit pas être vide.");
        }
        if (energieMax <= 0) {
            throw new IllegalArgumentException(
                    "L'énergie maximale doit être strictement positive.");
        }
        if (grille == null || grille.isEmpty()) {
            throw new IllegalArgumentException("La grille du niveau ne doit pas être vide.");
        }
        for (String ligne : grille) {
            if (ligne == null) {
                throw new IllegalArgumentException(
                        "Aucune ligne de la grille ne doit être nulle.");
            }
        }
        grille = List.copyOf(grille);
    }
}
