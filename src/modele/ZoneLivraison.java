package modele;

public final class ZoneLivraison extends CaseTerrain {

    @Override
    public boolean estFranchissable() {
        return true;
    }

    @Override
    public boolean estZoneLivraison() {
        return true;
    }
}
