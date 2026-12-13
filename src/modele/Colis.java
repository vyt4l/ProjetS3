package modele;

/**
 * Représente un colis identifié de manière unique par un entier positif ou nul.
 *
 * @param identifiant identifiant positif ou nul du colis
 */
public record Colis(int identifiant) {

    public Colis {
        if (identifiant < 0) {
            throw new IllegalArgumentException("L'identifiant du colis doit être positif ou nul.");
        }
    }
}
