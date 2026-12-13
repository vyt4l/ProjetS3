package modele;

import java.util.Objects;

/**
 * Action demandant au robot d'ouvrir une porte fermée située dans une direction voisine.
 *
 * @param direction direction de la porte voisine non nulle
 */
public record Ouvrir(Direction direction) implements Action {

    public Ouvrir {
        Objects.requireNonNull(direction, "La direction d'ouverture ne doit pas être nulle.");
    }
}
