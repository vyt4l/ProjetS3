package modele;

/**
 * Interface scellée représentant l'ensemble fermé des actions du robot.
 */
public sealed interface Action permits Deplacer, Ramasser, Deposer, Ouvrir {
}
