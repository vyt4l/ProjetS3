package modele;

/**
 * Case représentant une zone de livraison où le robot peut déposer des colis.
 */
public final class ZoneLivraison extends CaseTerrain {

    @Override
    public boolean estFranchissable() {
        return true;
    }

    @Override
    public boolean estZoneLivraison() {
        return true;
    }

    @Override
    public CaseTerrain copieIndependante() {
        return this;
    }
}
