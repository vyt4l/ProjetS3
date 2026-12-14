package io;

import java.util.List;

public record NiveauData(String nom, int energieMax, List<String> grille) {
    public NiveauData {
        if (nom == null || nom.isBlank() || energieMax <= 0 || grille == null || grille.isEmpty()) {
            throw new IllegalArgumentException("Donnees de niveau invalides.");
        }
        grille = List.copyOf(grille);
    }
}
