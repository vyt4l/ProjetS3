package solveur;

/**
 * Représente l'issue d'une tentative de résolution automatique d'un niveau.
 */
public enum StatutResolution {
    SOLUTION("solution"),
    AUCUNE_SOLUTION("aucune_solution"),
    LIMITE("limite");

    private final String valeurJson;

    StatutResolution(String valeurJson) {
        this.valeurJson = valeurJson;
    }

    /**
     * Retourne la valeur textuelle normalisée pour la sérialisation JSON.
     *
     * @return chaîne JSON correspondant à ce statut
     */
    public String valeurJson() {
        return valeurJson;
    }
}
