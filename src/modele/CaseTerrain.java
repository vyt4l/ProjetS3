package modele;

/**
 * Classe abstraite scellée représentant une case du terrain de la grille.
 */
public abstract sealed class CaseTerrain permits Sol, Mur, ZoneLivraison, StationRecharge, Porte {

    protected CaseTerrain() {
    }

    /**
     * Indique si le robot peut entrer sur cette case.
     *
     * @return {@code true} si la case est franchissable, {@code false} sinon
     */
    public abstract boolean estFranchissable();

    /**
     * Applique l'effet éventuel déclenché lorsque le robot entre sur cette case.
     *
     * @param robot le robot entrant sur la case
     */
    public void apresEntree(Robot robot) {
    }

    /**
     * Indique si cette case est une zone de livraison.
     *
     * @return {@code true} si un colis peut y être déposé, {@code false} sinon
     */
    public boolean estZoneLivraison() {
        return false;
    }

    /**
     * Indique si cette case est une porte actuellement ouverte.
     *
     * @return {@code true} pour une porte ouverte, {@code false} sinon
     */
    public boolean estPorteOuverte() {
        return false;
    }

    /**
     * Tente d'ouvrir cette case lorsqu'il s'agit d'une porte fermée.
     *
     * @return {@code true} si la porte vient d'être ouverte, {@code false} sinon
     */
    public boolean ouvrir() {
        return false;
    }

    /**
     * Retourne une copie indépendante de cette case.
     *
     * @return copie indépendante de la case
     */
    public abstract CaseTerrain copieIndependante();
}
