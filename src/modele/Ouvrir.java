package modele;

public record Ouvrir(Direction direction) implements Action {
    public Ouvrir {
        if (direction == null) {
            throw new IllegalArgumentException("Direction nulle.");
        }
    }
}
