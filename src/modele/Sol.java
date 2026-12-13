package modele;

/**
 * Case de sol libre toujours franchissable.
 */
public final class Sol extends CaseTerrain {

    @Override
    public boolean estFranchissable() {
        return true;
    }

    @Override
    public CaseTerrain copieIndependante() {
        return this;
    }
}
