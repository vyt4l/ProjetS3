package modele;

public record Position(int ligne, int colonne) implements Comparable<Position> {

    public Position voisine(Direction direction) {
        if (direction == null) {
            throw new IllegalArgumentException("Direction nulle.");
        }
        return new Position(ligne + direction.dLigne(), colonne + direction.dColonne());
    }

    @Override
    public int compareTo(Position autre) {
        int cmp = Integer.compare(ligne, autre.ligne);
        return cmp != 0 ? cmp : Integer.compare(colonne, autre.colonne);
    }
}
