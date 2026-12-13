package modele;

import java.util.Objects;

/**
 * Représente une position sur la grille repérée par sa ligne puis sa colonne.
 *
 * @param ligne   indice de ligne (à partir de 0 dans la grille)
 * @param colonne indice de colonne (à partir de 0 dans la grille)
 */
public record Position(int ligne, int colonne) implements Comparable<Position> {

    /**
     * Calcule la position voisine dans la direction indiquée.
     *
     * @param direction direction du déplacement
     * @return nouvelle position voisine
     */
    public Position voisine(Direction direction) {
        Objects.requireNonNull(direction, "La direction ne doit pas être nulle.");
        return new Position(ligne + direction.deltaLigne(), colonne + direction.deltaColonne());
    }

    @Override
    public int compareTo(Position autre) {
        Objects.requireNonNull(autre, "La position à comparer ne doit pas être nulle.");
        int comparaisonLigne = Integer.compare(ligne, autre.ligne);
        if (comparaisonLigne != 0) {
            return comparaisonLigne;
        }
        return Integer.compare(colonne, autre.colonne);
    }
}
