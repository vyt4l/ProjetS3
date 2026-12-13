package modele;

/**
 * Porte fermée par défaut, pouvant être ouverte définitivement à l'aide d'une clé.
 */
public final class Porte extends CaseTerrain {

    private boolean ouverte;

    /**
     * Crée une porte initialement fermée.
     */
    public Porte() {
        this(false);
    }

    /**
     * Crée une porte dans l'état spécifié.
     *
     * @param ouverte {@code true} si la porte est initialement ouverte, {@code false} sinon
     */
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
    public CaseTerrain copieIndependante() {
        return new Porte(ouverte);
    }
}
