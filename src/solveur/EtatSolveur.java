package solveur;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import modele.Jeu;
import modele.Position;

public record EtatSolveur(
        Position positionRobot,
        int energie,
        boolean colisPorte,
        int colisLivres,
        int cles,
        Set<Position> colisAuSol,
        Set<Position> clesAuSol,
        Set<Position> portesOuvertes) {

    public EtatSolveur {
        if (positionRobot == null || energie < 0 || colisLivres < 0 || cles < 0) {
            throw new IllegalArgumentException("Etat du solveur invalide.");
        }
        colisAuSol = copierPositions(colisAuSol);
        clesAuSol = copierPositions(clesAuSol);
        portesOuvertes = copierPositions(portesOuvertes);
    }

    public static EtatSolveur depuisJeu(Jeu jeu) {
        if (jeu == null) {
            throw new IllegalArgumentException("Jeu nul.");
        }
        return new EtatSolveur(
                jeu.positionRobot(),
                jeu.energieRobot(),
                jeu.robotPorteColis(),
                jeu.colisLivres(),
                jeu.clesRobot(),
                jeu.positionsColisAuSol(),
                jeu.positionsClesAuSol(),
                jeu.positionsPortesOuvertes());
    }

    private static Set<Position> copierPositions(Set<Position> source) {
        if (source == null || source.contains(null)) {
            throw new IllegalArgumentException("Ensemble de positions invalide.");
        }
        return Collections.unmodifiableSet(new HashSet<>(source));
    }
}
