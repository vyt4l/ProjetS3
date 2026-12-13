package modele;

/**
 * Case de mur toujours infranchissable.
 */
public final class Mur extends CaseTerrain {

    @Override
    public boolean estFranchissable() {
        return false;
    }

    @Override
    public CaseTerrain copieIndependante() {
        return this;
    }
}
