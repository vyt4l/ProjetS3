package io;

import modele.Action;
import modele.Deplacer;
import modele.Deposer;
import modele.Direction;
import modele.Ouvrir;
import modele.Ramasser;

/**
 * Conversion bidirectionnelle entre les noms d'actions du protocole JSON et le type {@link Action}.
 */
public final class ConvertisseurAction {

    private ConvertisseurAction() {
    }

    /**
     * Convertit un nom d'action du protocole (sensible à la casse) en instance d'{@link Action}.
     *
     * @param nom nom exact de l'action
     * @return action correspondante du modèle
     * @throws IllegalArgumentException si le nom est nul ou inconnu
     */
    public static Action depuisNom(String nom) {
        if (nom == null) {
            throw new IllegalArgumentException("Le nom d'action ne doit pas être nul.");
        }
        return switch (nom) {
            case "HAUT" -> new Deplacer(Direction.HAUT);
            case "BAS" -> new Deplacer(Direction.BAS);
            case "GAUCHE" -> new Deplacer(Direction.GAUCHE);
            case "DROITE" -> new Deplacer(Direction.DROITE);
            case "RAMASSER" -> new Ramasser();
            case "DEPOSER" -> new Deposer();
            case "OUVRIR_HAUT" -> new Ouvrir(Direction.HAUT);
            case "OUVRIR_BAS" -> new Ouvrir(Direction.BAS);
            case "OUVRIR_GAUCHE" -> new Ouvrir(Direction.GAUCHE);
            case "OUVRIR_DROITE" -> new Ouvrir(Direction.DROITE);
            default -> throw new IllegalArgumentException("Action inconnue : " + nom);
        };
    }

    /**
     * Convertit une {@link Action} du modèle vers son nom exact dans le protocole JSON.
     *
     * @param action action à convertir
     * @return nom canonique de l'action
     * @throws IllegalArgumentException si l'action est nulle
     */
    public static String versNom(Action action) {
        if (action == null) {
            throw new IllegalArgumentException("L'action ne doit pas être nulle.");
        }
        return switch (action) {
            case Deplacer(var direction) -> direction.name();
            case Ramasser ramasser -> "RAMASSER";
            case Deposer deposer -> "DEPOSER";
            case Ouvrir(var direction) -> "OUVRIR_" + direction.name();
        };
    }
}
