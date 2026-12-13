package modele;

/**
 * Représente les quatre directions cardinales de déplacement sur la grille.
 */
public enum Direction {
    HAUT(-1, 0),
    BAS(1, 0),
    GAUCHE(0, -1),
    DROITE(0, 1);

    private final int deltaLigne;
    private final int deltaColonne;

    Direction(int deltaLigne, int deltaColonne) {
        this.deltaLigne = deltaLigne;
        this.deltaColonne = deltaColonne;
    }

    /**
     * Retourne le déplacement vertical associé à cette direction.
     *
     * @return variation de ligne (-1, 0 ou 1)
     */
    public int deltaLigne() {
        return deltaLigne;
    }

    /**
     * Retourne le déplacement horizontal associé à cette direction.
     *
     * @return variation de colonne (-1, 0 ou 1)
     */
    public int deltaColonne() {
        return deltaColonne;
    }
}
