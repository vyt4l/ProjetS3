package solveur;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import modele.Jeu;
import modele.Position;

/**
 * Représente l'état logique complet et immuable d'une partie utilisé pour la déduplication BFS.
 *
 * @param positionRobot  position courante du robot
 * @param energie        énergie restante du robot
 * @param colisPorte     {@code true} si le robot porte actuellement un colis
 * @param colisLivres    nombre de colis déjà livrés
 * @param cles           nombre de clés portées par le robot
 * @param colisAuSol     ensemble immuable des positions des colis encore au sol
 * @param clesAuSol      ensemble immuable des positions des clés encore au sol
 * @param portesOuvertes ensemble immuable des positions des portes ouvertes
 */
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
        Objects.requireNonNull(positionRobot, "La position du robot ne doit pas être nulle.");
        if (energie < 0) {
            throw new IllegalArgumentException("L'énergie ne peut pas être négative.");
        }
        if (colisLivres < 0) {
            throw new IllegalArgumentException(
                    "Le nombre de colis livrés ne peut pas être négatif.");
        }
        if (cles < 0) {
            throw new IllegalArgumentException("Le nombre de clés ne peut pas être négatif.");
        }
        colisAuSol = copierPositions(colisAuSol, "L'ensemble des colis au sol");
        clesAuSol = copierPositions(clesAuSol, "L'ensemble des clés au sol");
        portesOuvertes = copierPositions(portesOuvertes, "L'ensemble des portes ouvertes");
    }

    private static Set<Position> copierPositions(Set<Position> source, String libelle) {
        Objects.requireNonNull(source, libelle + " ne doit pas être nul.");
        Set<Position> copie = new HashSet<>(source.size());
        for (Position position : source) {
            Objects.requireNonNull(position, libelle + " ne doit contenir aucune position nulle.");
            copie.add(position);
        }
        return Collections.unmodifiableSet(copie);
    }

    /**
     * Construit un instantané d'état à partir de l'état courant d'une partie.
     *
     * @param jeu partie source non nulle
     * @return état immuable correspondant au jeu fourni
     */
    public static EtatSolveur depuisJeu(Jeu jeu) {
        Objects.requireNonNull(jeu, "Le jeu ne doit pas être nul.");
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
}
