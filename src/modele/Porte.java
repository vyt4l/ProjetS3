package modele;

public final class Porte extends CaseTerrain {

    private boolean ouverte;

    public Porte() {
        this(false);
    }

    public Porte(boolean ouverte) {
        this.ouverte = ouverte;
    }

    @Override
    public boolean estFranchissable() {
        return ouverte;
    }

    @Override
    public boolean estPorteOuverte() {
        return ouverte;
    }

    @Override
    public boolean ouvrir() {
        if (ouverte) {
            return false;
        }
        ouverte = true;
        return true;
    }

    @Override
    public CaseTerrain copier() {
        return new Porte(ouverte);
    }
}
