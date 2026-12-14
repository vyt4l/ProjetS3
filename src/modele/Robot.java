package modele;

import java.util.Optional;

public final class Robot {

    private Position position;
    private int energie;
    private final int energieMax;
    private Colis colisPorte;
    private int cles;

    public Robot(Position positionInitiale, int energieMax) {
        if (positionInitiale == null) {
            throw new IllegalArgumentException("Position initiale nulle.");
        }
        if (energieMax <= 0) {
            throw new IllegalArgumentException("L'energie maximale doit etre positive.");
        }
        this.position = positionInitiale;
        this.energie = energieMax;
        this.energieMax = energieMax;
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

    public void deplacerVers(Position nouvellePosition) {
        if (nouvellePosition == null) {
            throw new IllegalArgumentException("Position nulle.");
        }
        this.position = nouvellePosition;
    }

    public void consommerEnergie() {
        if (energie <= 0) {
            throw new IllegalStateException("Plus d'energie.");
        }
        energie--;
    }

    public void recharger() {
        energie = energieMax;
    }

    public boolean prendre(Colis colis) {
        if (colis == null) {
            throw new IllegalArgumentException("Colis nul.");
        }
        if (colisPorte != null) {
            return false;
        }
        colisPorte = colis;
        return true;
    }

    public Optional<Colis> deposer() {
        if (colisPorte == null) {
            return Optional.empty();
        }
        Colis depose = colisPorte;
        colisPorte = null;
        return Optional.of(depose);
    }

    public void ajouterCle() {
        cles++;
    }

    public boolean consommerCle() {
        if (cles <= 0) {
            return false;
        }
        cles--;
        return true;
    }

    public Robot copieIndependante() {
        return new Robot(position, energie, energieMax, colisPorte, cles);
    }
}
