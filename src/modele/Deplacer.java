package modele;

public record Deplacer(Direction direction) implements Action {
    public Deplacer {
        if (direction == null) {
            throw new IllegalArgumentException("Direction nulle.");
        }
    }
}
