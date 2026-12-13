package modele;

import java.util.Objects;
import java.util.Optional;

/**
 * Représente le robot de livraison, sa position, son énergie, son colis éventuel et ses clés.
 */
public final class Robot {

    private Position position;
    private int energie;
    private final int energieMax;
    private Colis colisPorte;
    private int cles;

    /**
     * Crée un robot à la position initiale avec son énergie maximale, sans colis ni clé.
     *
     * @param positionInitiale position de départ du robot
     * @param energieMax       énergie maximale strictement positive
     */
    public Robot(Position positionInitiale, int energieMax) {
        Objects.requireNonNull(positionInitiale, "La position initiale ne doit pas être nulle.");
        if (energieMax <= 0) {
            throw new IllegalArgumentException("L'énergie maximale doit être strictement positive.");
        }
        this.position = positionInitiale;
        this.energie = energieMax;
        this.energieMax = energieMax;
        this.colisPorte = null;
        this.cles = 0;
    }

    private Robot(Position position, int energie, int energieMax, Colis colisPorte, int cles) {
        this.position = position;
        this.energie = energie;
        this.energieMax = energieMax;
        this.colisPorte = colisPorte;
        this.cles = cles;
    }

    public Position position() {
        return position;
    }

    public int energie() {
        return energie;
    }

    public int energieMax() {
        return energieMax;
    }

    public boolean porteColis() {
        return colisPorte != null;
    }

    public int cles() {
        return cles;
    }

    /**
     * Déplace le robot vers une nouvelle position.
     *
     * @param nouvellePosition position d'arrivée non nulle
     */
    public void deplacerVers(Position nouvellePosition) {
        this.position = Objects.requireNonNull(
                nouvellePosition, "La nouvelle position ne doit pas être nulle.");
    }

    /**
     * Consomme une unité d'énergie.
     */
    public void consommerEnergie() {
        if (energie <= 0) {
            throw new IllegalStateException("Le robot n'a plus d'énergie.");
        }
        energie--;
    }

    /**
     * Recharge l'énergie du robot à son maximum.
     */
    public void recharger() {
        energie = energieMax;
    }

    /**
     * Fait prendre un colis au robot s'il n'en porte pas déjà un.
     *
     * @param colis colis à prendre
     * @return {@code true} si le colis a été pris, {@code false} si le robot porte déjà un colis
     */
    public boolean prendre(Colis colis) {
        Objects.requireNonNull(colis, "Le colis ne doit pas être nul.");
        if (colisPorte != null) {
            return false;
        }
        colisPorte = colis;
        return true;
    }

    /**
     * Dépose et retourne le colis actuellement porté, s'il existe.
     *
     * @return le colis déposé, ou {@code Optional.empty()} si le robot ne porte rien
     */
    public Optional<Colis> deposer() {
        if (colisPorte == null) {
            return Optional.empty();
        }
        Colis colisDepose = colisPorte;
        colisPorte = null;
        return Optional.of(colisDepose);
    }

    /**
     * Ajoute une clé à l'inventaire du robot.
     */
    public void ajouterCle() {
        cles++;
    }

    /**
     * Consomme une clé si le robot en possède au moins une.
     *
     * @return {@code true} si une clé a été consommée, {@code false} sinon
     */
    public boolean consommerCle() {
        if (cles <= 0) {
            return false;
        }
        cles--;
        return true;
    }

    /**
     * Retourne une copie indépendante de l'état complet du robot.
     *
     * @return copie indépendante du robot
     */
    public Robot copieIndependante() {
        return new Robot(position, energie, energieMax, colisPorte, cles);
    }
}
