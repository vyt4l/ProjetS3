package modele;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class Grille {

    private final CaseTerrain[][] cases;
    private final Map<Position, Colis> colisAuSol;
    private final Set<Position> clesAuSol;

    public Grille(CaseTerrain[][] cases, Map<Position, Colis> colisAuSol, Set<Position> clesAuSol) {
        if (cases == null || cases.length == 0 || cases[0] == null || cases[0].length == 0) {
            throw new IllegalArgumentException("La grille doit etre non vide.");
        }
        if (colisAuSol == null || clesAuSol == null) {
            throw new IllegalArgumentException("Les ensembles d'objets ne peuvent pas etre nuls.");
        }
        this.cases = copierTerrain(cases);
        this.colisAuSol = new HashMap<>();
        for (var entree : colisAuSol.entrySet()) {
            verifierPositionValide(entree.getKey());
            if (entree.getValue() == null) {
                throw new IllegalArgumentException("Colis nul.");
            }
            this.colisAuSol.put(entree.getKey(), entree.getValue());
        }
        this.clesAuSol = new HashSet<>();
        for (Position pos : clesAuSol) {
            verifierPositionValide(pos);
            this.clesAuSol.add(pos);
        }
    }

    private static CaseTerrain[][] copierTerrain(CaseTerrain[][] source) {
        int hauteur = source.length;
        int largeur = source[0].length;
        CaseTerrain[][] copie = new CaseTerrain[hauteur][largeur];
        for (int l = 0; l < hauteur; l++) {
            if (source[l] == null || source[l].length != largeur) {
                throw new IllegalArgumentException("La grille doit etre rectangulaire.");
            }
            for (int c = 0; c < largeur; c++) {
                if (source[l][c] == null) {
                    throw new IllegalArgumentException("Case nulle dans la grille.");
                }
                copie[l][c] = source[l][c].copier();
            }
        }
        return copie;
    }

    private void verifierPositionValide(Position pos) {
        if (!estDansLimites(pos)) {
            throw new IllegalArgumentException("Position hors limites : " + pos);
        }
    }

    public int hauteur() {
        return cases.length;
    }

    public int largeur() {
        return cases[0].length;
    }

    public boolean estDansLimites(Position pos) {
        return pos != null
                && pos.ligne() >= 0 && pos.ligne() < hauteur()
                && pos.colonne() >= 0 && pos.colonne() < largeur();
    }

    public CaseTerrain caseA(Position pos) {
        verifierPositionValide(pos);
        return cases[pos.ligne()][pos.colonne()].copier();
    }

    boolean ouvrirCase(Position pos) {
        verifierPositionValide(pos);
        return cases[pos.ligne()][pos.colonne()].ouvrir();
    }

    public boolean aZoneLivraison() {
        for (int l = 0; l < hauteur(); l++) {
            for (int c = 0; c < largeur(); c++) {
                if (cases[l][c].estZoneLivraison()) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean aColis(Position pos) {
        return estDansLimites(pos) && colisAuSol.containsKey(pos);
    }

    public Colis retirerColis(Position pos) {
        Colis colis = colisAuSol.remove(pos);
        if (colis == null) {
            throw new IllegalStateException("Aucun colis en " + pos);
        }
        return colis;
    }

    public boolean aCle(Position pos) {
        return estDansLimites(pos) && clesAuSol.contains(pos);
    }

    public boolean retirerCle(Position pos) {
        return pos != null && clesAuSol.remove(pos);
    }

    public Set<Position> positionsColisAuSol() {
        return Collections.unmodifiableSet(new HashSet<>(colisAuSol.keySet()));
    }

    public Set<Position> positionsClesAuSol() {
        return Collections.unmodifiableSet(new HashSet<>(clesAuSol));
    }

    public Set<Position> positionsPortesOuvertes() {
        Set<Position> ouvertes = new HashSet<>();
        for (int l = 0; l < hauteur(); l++) {
            for (int c = 0; c < largeur(); c++) {
                if (cases[l][c].estPorteOuverte()) {
                    ouvertes.add(new Position(l, c));
                }
            }
        }
        return Collections.unmodifiableSet(ouvertes);
    }

    public Grille copieIndependante() {
        return new Grille(cases, colisAuSol, clesAuSol);
    }
}
