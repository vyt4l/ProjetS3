package modele;

public record Colis(int id) {
    public Colis {
        if (id < 0) {
            throw new IllegalArgumentException("Identifiant de colis invalide.");
        }
    }
}
