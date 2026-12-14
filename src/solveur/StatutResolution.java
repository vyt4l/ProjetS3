package solveur;

public enum StatutResolution {
    SOLUTION("solution"),
    AUCUNE_SOLUTION("aucune_solution"),
    LIMITE("limite");

    private final String valeurJson;

    StatutResolution(String valeurJson) {
        this.valeurJson = valeurJson;
    }

    public String valeurJson() {
        return valeurJson;
    }
}
