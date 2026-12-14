package modele;

public abstract sealed class CaseTerrain
        permits Sol, Mur, ZoneLivraison, StationRecharge, Porte {

    public abstract boolean estFranchissable();

    public void apresEntree(Robot robot) {
    }

    public boolean estZoneLivraison() {
        return false;
    }

    public boolean estPorteOuverte() {
        return false;
    }

    public boolean ouvrir() {
        return false;
    }

    public CaseTerrain copier() {
        return this;
    }
}
