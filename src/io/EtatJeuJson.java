package io;

import java.util.ArrayList;
import java.util.List;

/**
 * Représentation sérialisable en JSON de l'état complet d'une partie (mode {@code --test}).
 *
 * @param position       position {@code [ligne, colonne]} du robot
 * @param energie        énergie restante du robot
 * @param colisPorte     {@code true} si le robot porte actuellement un colis
 * @param colisAuSol     positions {@code [ligne, colonne]} des colis encore au sol
 * @param colisLivres    nombre de colis déjà livrés
 * @param cles           nombre de clés détenues par le robot
 * @param clesAuSol      positions {@code [ligne, colonne]} des clés encore au sol
 * @param portesOuvertes positions {@code [ligne, colonne]} des portes ouvertes
 * @param gagne          {@code true} si tous les colis ont été livrés
 */
public record EtatJeuJson(
        List<Integer> position,
        int energie,
        boolean colisPorte,
        List<List<Integer>> colisAuSol,
        int colisLivres,
        int cles,
        List<List<Integer>> clesAuSol,
        List<List<Integer>> portesOuvertes,
        boolean gagne) {

    public EtatJeuJson {
        position = copierPosition(position, "position");
        if (energie < 0) {
            throw new IllegalArgumentException("L'énergie ne peut pas être négative.");
        }
        colisAuSol = copierPositions(colisAuSol, "colisAuSol");
        if (colisLivres < 0) {
            throw new IllegalArgumentException("Le nombre de colis livrés ne peut pas être négatif.");
        }
        if (cles < 0) {
            throw new IllegalArgumentException("Le nombre de clés ne peut pas être négatif.");
        }
        clesAuSol = copierPositions(clesAuSol, "clesAuSol");
        portesOuvertes = copierPositions(portesOuvertes, "portesOuvertes");
    }

    private static List<Integer> copierPosition(List<Integer> coordonnees, String nomChamp) {
        if (coordonnees == null
                || coordonnees.size() != 2
                || coordonnees.get(0) == null
                || coordonnees.get(1) == null) {
            throw new IllegalArgumentException(
                    "Le champ '" + nomChamp + "' doit contenir des positions de deux entiers.");
        }
        return List.copyOf(coordonnees);
    }

    private static List<List<Integer>> copierPositions(
            List<List<Integer>> positions, String nomChamp) {
        if (positions == null) {
            throw new IllegalArgumentException(
                    "La liste '" + nomChamp + "' ne doit pas être nulle.");
        }
        List<List<Integer>> copie = new ArrayList<>(positions.size());
        for (List<Integer> coordonnees : positions) {
            copie.add(copierPosition(coordonnees, nomChamp));
        }
        return List.copyOf(copie);
    }
}
