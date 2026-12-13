package modele;

import java.util.Objects;

/**
 * Action demandant au robot de se déplacer d'une case dans une direction donnée.
 *
 * @param direction direction de déplacement non nulle
 */
public record Deplacer(Direction direction) implements Action {

    public Deplacer {
        Objects.requireNonNull(direction, "La direction de déplacement ne doit pas être nulle.");
    }
}
