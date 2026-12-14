package modele;

import java.util.Set;

public final class Jeu {

    private final String nomNiveau;
    private final Grille grille;
    private final Robot robot;
    private final int nombreInitialColis;
    private int colisLivres;

    public Jeu(String nomNiveau, Grille grille, Robot robot) {
        if (nomNiveau == null || nomNiveau.isBlank()) {
            throw new IllegalArgumentException("Nom de niveau vide.");
        }
        if (grille == null || robot == null) {
            throw new IllegalArgumentException("Grille ou robot nul.");
        }
        if (!grille.estDansLimites(robot.position())) {
            throw new IllegalArgumentException("Robot hors limites.");
        }
        int totalColis = grille.positionsColisAuSol().size() + (robot.porteColis() ? 1 : 0);
        if (totalColis < 1 || !grille.aZoneLivraison()) {
            throw new IllegalArgumentException("Il faut au moins un colis et une zone de livraison.");
        }
        this.nomNiveau = nomNiveau;
        this.grille = grille.copieIndependante();
        this.robot = robot.copieIndependante();
        this.nombreInitialColis = totalColis;
        this.colisLivres = 0;
    }

    private Jeu(String nomNiveau, Grille grille, Robot robot, int nombreInitialColis, int colisLivres) {
        this.nomNiveau = nomNiveau;
        this.grille = grille.copieIndependante();
        this.robot = robot.copieIndependante();
        this.nombreInitialColis = nombreInitialColis;
        this.colisLivres = colisLivres;
    }

    public boolean executer(Action action) {
        if (action == null) {
            throw new IllegalArgumentException("Action nulle.");
        }
        return switch (action) {
            case Deplacer(var dir) -> deplacer(dir);
            case Ramasser r -> ramasser();
            case Deposer d -> deposer();
            case Ouvrir(var dir) -> ouvrir(dir);
        };
    }

    private boolean deplacer(Direction dir) {
        if (robot.energie() <= 0) {
            return false;
        }
        Position ciblePos = robot.position().voisine(dir);
        if (!grille.estDansLimites(ciblePos)) {
            return false;
        }
        CaseTerrain cible = grille.caseA(ciblePos);
        if (!cible.estFranchissable()) {
            return false;
        }
        robot.deplacerVers(ciblePos);
        robot.consommerEnergie();
        cible.apresEntree(robot);
        return true;
    }

    private boolean ramasser() {
        Position pos = robot.position();
        boolean pris = false;
        if (!robot.porteColis() && grille.aColis(pos)) {
            robot.prendre(grille.retirerColis(pos));
            pris = true;
        }
        if (grille.aCle(pos)) {
            grille.retirerCle(pos);
            robot.ajouterCle();
            pris = true;
        }
        return pris;
    }

    private boolean deposer() {
        if (!robot.porteColis() || !grille.caseA(robot.position()).estZoneLivraison()) {
            return false;
        }
        robot.deposer();
        colisLivres++;
        return true;
    }

    private boolean ouvrir(Direction dir) {
        if (robot.cles() <= 0) {
            return false;
        }
        Position ciblePos = robot.position().voisine(dir);
        if (!grille.estDansLimites(ciblePos) || !grille.ouvrirCase(ciblePos)) {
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

    public CaseTerrain caseA(Position pos) {
        return grille.caseA(pos);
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

    public boolean aColisAuSol(Position pos) {
        return grille.aColis(pos);
    }

    public boolean aCleAuSol(Position pos) {
        return grille.aCle(pos);
    }

    public Jeu copieIndependante() {
        return new Jeu(nomNiveau, grille, robot, nombreInitialColis, colisLivres);
    }
}
