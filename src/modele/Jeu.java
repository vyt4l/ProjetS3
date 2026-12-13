package modele;

import java.util.Objects;
import java.util.Set;

/**
 * Encapsule l'état complet d'une partie et applique l'ensemble des règles du jeu.
 */
public final class Jeu {

    private final String nomNiveau;
    private final Grille grille;
    private final Robot robot;
    private final int nombreInitialColis;
    private int colisLivres;

    /**
     * Crée une nouvelle partie à partir d'un nom de niveau, d'une grille et d'un robot.
     *
     * @param nomNiveau nom non vide du niveau
     * @param grille    grille initiale du niveau (copiée indépendamment)
     * @param robot     robot initial du niveau (copié indépendamment)
     */
    public Jeu(String nomNiveau, Grille grille, Robot robot) {
        if (nomNiveau == null || nomNiveau.isBlank()) {
            throw new IllegalArgumentException("Le nom du niveau ne doit pas être vide.");
        }
        Objects.requireNonNull(grille, "La grille ne doit pas être nulle.");
        Objects.requireNonNull(robot, "Le robot ne doit pas être nul.");
        if (!grille.estDansLimites(robot.position())) {
            throw new IllegalArgumentException("La position du robot est hors des limites de la grille.");
        }
        int totalColis = grille.positionsColisAuSol().size() + (robot.porteColis() ? 1 : 0);
        if (totalColis < 1) {
            throw new IllegalArgumentException("Le niveau doit contenir au moins un colis.");
        }
        if (!grille.aZoneLivraison()) {
            throw new IllegalArgumentException(
                    "Le niveau doit contenir au moins une zone de livraison.");
        }
        this.nomNiveau = nomNiveau;
        this.grille = grille.copieIndependante();
        this.robot = robot.copieIndependante();
        this.nombreInitialColis = totalColis;
        this.colisLivres = 0;
    }

    private Jeu(
            String nomNiveau,
            Grille grille,
            Robot robot,
            int nombreInitialColis,
            int colisLivres) {
        this.nomNiveau = nomNiveau;
        this.grille = grille.copieIndependante();
        this.robot = robot.copieIndependante();
        this.nombreInitialColis = nombreInitialColis;
        this.colisLivres = colisLivres;
    }

    /**
     * Exécute une action selon les règles du jeu.
     * Une action impossible laisse l'état intact et retourne {@code false}.
     *
     * @param action action à exécuter
     * @return {@code true} si l'action a réussi et modifié l'état, {@code false} sinon
     */
    public boolean executer(Action action) {
        Objects.requireNonNull(action, "L'action ne doit pas être nulle.");
        return switch (action) {
            case Deplacer(var direction) -> executerDeplacement(direction);
            case Ramasser ramasser -> executerRamassage();
            case Deposer deposer -> executerDepot();
            case Ouvrir(var direction) -> executerOuverture(direction);
        };
    }

    private boolean executerDeplacement(Direction direction) {
        if (robot.energie() <= 0) {
            return false;
        }
        Position destination = robot.position().voisine(direction);
        if (!grille.estDansLimites(destination)) {
            return false;
        }
        CaseTerrain cible = grille.caseA(destination);
        if (!cible.estFranchissable()) {
            return false;
        }
        robot.deplacerVers(destination);
        robot.consommerEnergie();
        cible.apresEntree(robot);
        return true;
    }

    private boolean executerRamassage() {
        Position position = robot.position();
        boolean aRamasse = false;
        if (!robot.porteColis() && grille.aColis(position)) {
            Colis colis = grille.retirerColis(position);
            robot.prendre(colis);
            aRamasse = true;
        }
        if (grille.aCle(position)) {
            grille.retirerCle(position);
            robot.ajouterCle();
            aRamasse = true;
        }
        return aRamasse;
    }

    private boolean executerDepot() {
        if (!robot.porteColis()) {
            return false;
        }
        if (!grille.caseA(robot.position()).estZoneLivraison()) {
            return false;
        }
        robot.deposer();
        colisLivres++;
        return true;
    }

    private boolean executerOuverture(Direction direction) {
        if (robot.cles() <= 0) {
            return false;
        }
        Position destination = robot.position().voisine(direction);
        if (!grille.estDansLimites(destination)) {
            return false;
        }
        if (!grille.ouvrirCase(destination)) {
            return false;
        }
        robot.consommerCle();
        return true;
    }

    public boolean estGagne() {
        return colisLivres == nombreInitialColis;
    }

    public String nomNiveau() {
        return nomNiveau;
    }

    public int hauteurGrille() {
        return grille.hauteur();
    }

    public int largeurGrille() {
        return grille.largeur();
    }

    /**
     * Retourne une vue indépendante de la case située à la position demandée.
     *
     * @param position position dans les limites de la grille
     * @return copie indépendante de la case de terrain
     */
    public CaseTerrain caseA(Position position) {
        return grille.caseA(position);
    }

    public Position positionRobot() {
        return robot.position();
    }

    public int energieRobot() {
        return robot.energie();
    }

    public int energieMaxRobot() {
        return robot.energieMax();
    }

    public boolean robotPorteColis() {
        return robot.porteColis();
    }

    public int clesRobot() {
        return robot.cles();
    }

    public int colisLivres() {
        return colisLivres;
    }

    public int nombreInitialColis() {
        return nombreInitialColis;
    }

    public Set<Position> positionsColisAuSol() {
        return grille.positionsColisAuSol();
    }

    public Set<Position> positionsClesAuSol() {
        return grille.positionsClesAuSol();
    }

    public Set<Position> positionsPortesOuvertes() {
        return grille.positionsPortesOuvertes();
    }

    public boolean aColisAuSol(Position position) {
        return grille.aColis(position);
    }

    public boolean aCleAuSol(Position position) {
        return grille.aCle(position);
    }

    /**
     * Retourne une copie indépendante de toute la partie.
     *
     * @return nouvelle instance indépendante de {@code Jeu}
     */
    public Jeu copieIndependante() {
        return new Jeu(nomNiveau, grille, robot, nombreInitialColis, colisLivres);
    }
}
