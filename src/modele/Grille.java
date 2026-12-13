package modele;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Représente la grille rectangulaire du niveau, ses cases de terrain et les objets au sol.
 */
public final class Grille {

    private final int hauteur;
    private final int largeur;
    private final CaseTerrain[][] cases;
    private final Map<Position, Colis> colisAuSol;
    private final Set<Position> clesAuSol;

    /**
     * Crée une grille rectangulaire validée avec copie défensive du terrain et des objets au sol.
     *
     * @param cases      matrice rectangulaire non vide de cases de terrain
     * @param colisAuSol colis posés au sol indexés par position
     * @param clesAuSol  positions des clés posées au sol
     */
    public Grille(CaseTerrain[][] cases, Map<Position, Colis> colisAuSol, Set<Position> clesAuSol) {
        Objects.requireNonNull(cases, "Le tableau des cases ne doit pas être nul.");
        Objects.requireNonNull(colisAuSol, "La table des colis au sol ne doit pas être nulle.");
        Objects.requireNonNull(clesAuSol, "L'ensemble des clés au sol ne doit pas être nul.");
        if (cases.length < 1 || cases[0] == null || cases[0].length < 1) {
            throw new IllegalArgumentException("La grille doit être non vide.");
        }
        this.hauteur = cases.length;
        this.largeur = cases[0].length;
        this.cases = copierCases(cases, this.hauteur, this.largeur);
        this.colisAuSol = copierColis(colisAuSol, this.hauteur, this.largeur);
        this.clesAuSol = copierCles(clesAuSol, this.hauteur, this.largeur);
    }

    private Grille(
            int hauteur,
            int largeur,
            CaseTerrain[][] cases,
            Map<Position, Colis> colisAuSol,
            Set<Position> clesAuSol) {
        this.hauteur = hauteur;
        this.largeur = largeur;
        this.cases = new CaseTerrain[hauteur][largeur];
        for (int ligne = 0; ligne < hauteur; ligne++) {
            for (int colonne = 0; colonne < largeur; colonne++) {
                this.cases[ligne][colonne] = cases[ligne][colonne].copieIndependante();
            }
        }
        this.colisAuSol = new HashMap<>(colisAuSol);
        this.clesAuSol = new HashSet<>(clesAuSol);
    }

    private static CaseTerrain[][] copierCases(CaseTerrain[][] source, int hauteur, int largeur) {
        CaseTerrain[][] copie = new CaseTerrain[hauteur][largeur];
        for (int ligne = 0; ligne < hauteur; ligne++) {
            if (source[ligne] == null || source[ligne].length != largeur) {
                throw new IllegalArgumentException("La grille doit être rectangulaire.");
            }
            for (int colonne = 0; colonne < largeur; colonne++) {
                CaseTerrain cellule = source[ligne][colonne];
                if (cellule == null) {
                    throw new IllegalArgumentException("Aucune case de la grille ne doit être nulle.");
                }
                copie[ligne][colonne] = cellule.copieIndependante();
            }
        }
        return copie;
    }

    private static Map<Position, Colis> copierColis(
            Map<Position, Colis> source, int hauteur, int largeur) {
        Map<Position, Colis> copie = new HashMap<>();
        for (Map.Entry<Position, Colis> entree : source.entrySet()) {
            Position position = Objects.requireNonNull(
                    entree.getKey(), "La position d'un colis ne doit pas être nulle.");
            Colis colis = Objects.requireNonNull(
                    entree.getValue(), "Un colis au sol ne doit pas être nul.");
            verifierDansLimites(position, hauteur, largeur);
            copie.put(position, colis);
        }
        return copie;
    }

    private static Set<Position> copierCles(Set<Position> source, int hauteur, int largeur) {
        Set<Position> copie = new HashSet<>();
        for (Position position : source) {
            Objects.requireNonNull(position, "La position d'une clé ne doit pas être nulle.");
            verifierDansLimites(position, hauteur, largeur);
            copie.add(position);
        }
        return copie;
    }

    private static void verifierDansLimites(Position position, int hauteur, int largeur) {
        if (!estDansLimites(position, hauteur, largeur)) {
            throw new IllegalArgumentException("Position hors limites : " + position);
        }
    }

    private static boolean estDansLimites(Position position, int hauteur, int largeur) {
        if (position == null) {
            return false;
        }
        return position.ligne() >= 0
                && position.ligne() < hauteur
                && position.colonne() >= 0
                && position.colonne() < largeur;
    }

    public int hauteur() {
        return hauteur;
    }

    public int largeur() {
        return largeur;
    }

    public boolean estDansLimites(Position position) {
        return estDansLimites(position, hauteur, largeur);
    }

    /**
     * Retourne une copie indépendante de la case de terrain située à la position demandée.
     *
     * @param position position dans les limites de la grille
     * @return copie indépendante de la case de terrain correspondante
     */
    public CaseTerrain caseA(Position position) {
        verifierDansLimites(position, hauteur, largeur);
        return cases[position.ligne()][position.colonne()].copieIndependante();
    }

    boolean ouvrirCase(Position position) {
        verifierDansLimites(position, hauteur, largeur);
        return cases[position.ligne()][position.colonne()].ouvrir();
    }

    /**
     * Indique si la grille contient au moins une zone de livraison.
     *
     * @return {@code true} s'il existe au moins une zone de livraison, {@code false} sinon
     */
    public boolean aZoneLivraison() {
        for (int ligne = 0; ligne < hauteur; ligne++) {
            for (int colonne = 0; colonne < largeur; colonne++) {
                if (cases[ligne][colonne].estZoneLivraison()) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean aColis(Position position) {
        if (!estDansLimites(position)) {
            return false;
        }
        return colisAuSol.containsKey(position);
    }

    /**
     * Retire et retourne le colis posé à la position indiquée.
     *
     * @param position position du colis à retirer
     * @return colis retiré du sol
     */
    public Colis retirerColis(Position position) {
        if (position == null) {
            throw new IllegalStateException("Aucun colis à une position nulle.");
        }
        Colis colis = colisAuSol.remove(position);
        if (colis == null) {
            throw new IllegalStateException("Aucun colis à la position : " + position);
        }
        return colis;
    }

    public boolean aCle(Position position) {
        if (!estDansLimites(position)) {
            return false;
        }
        return clesAuSol.contains(position);
    }

    public boolean retirerCle(Position position) {
        if (position == null) {
            return false;
        }
        return clesAuSol.remove(position);
    }

    public Set<Position> positionsColisAuSol() {
        return Collections.unmodifiableSet(new HashSet<>(colisAuSol.keySet()));
    }

    public Set<Position> positionsClesAuSol() {
        return Collections.unmodifiableSet(new HashSet<>(clesAuSol));
    }

    public Set<Position> positionsPortesOuvertes() {
        Set<Position> ouvertes = new HashSet<>();
        for (int ligne = 0; ligne < hauteur; ligne++) {
            for (int colonne = 0; colonne < largeur; colonne++) {
                if (cases[ligne][colonne].estPorteOuverte()) {
                    ouvertes.add(new Position(ligne, colonne));
                }
            }
        }
        return Collections.unmodifiableSet(ouvertes);
    }

    /**
     * Retourne une copie indépendante de la grille, incluant l'état des portes et des objets.
     *
     * @return copie indépendante de la grille
     */
    public Grille copieIndependante() {
        return new Grille(hauteur, largeur, cases, colisAuSol, clesAuSol);
    }
}
